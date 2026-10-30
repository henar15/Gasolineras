package com.example.gasolineras.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.example.gasolineras.core.platform.PlatformFeatures
import com.example.gasolineras.core.platform.rememberAlertsControl
import com.example.gasolineras.core.theme.LocalNavAnimatedVisibilityScope
import com.example.gasolineras.core.theme.LocalSharedTransitionScope
import com.example.gasolineras.features.explore.ui.ExploreEvent
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.explore.ui.Tool
import com.example.gasolineras.features.explore.ui.paneDetailId
import com.example.gasolineras.features.favorites.ui.FavoritesScreen
import com.example.gasolineras.features.favorites.ui.FavoritesViewModel
import com.example.gasolineras.features.garage.ui.GarageScreen
import com.example.gasolineras.features.garage.ui.GarageViewModel
import com.example.gasolineras.features.garage.ui.ProfileEditorScreen
import com.example.gasolineras.features.garage.ui.ProfileEditorViewModel
import com.example.gasolineras.features.garage.ui.RefuelsScreen
import com.example.gasolineras.features.garage.ui.RefuelsViewModel
import com.example.gasolineras.features.route.ui.RouteScreen
import com.example.gasolineras.features.route.ui.RouteViewModel
import com.example.gasolineras.features.stationdetail.ui.DetailScreen
import com.example.gasolineras.features.stationdetail.ui.StationDetailViewModel
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The navigation root: the back stack, the screens of every [Route] and what each one needs from the others. It is the
 * only place that knows all the features.
 *
 * @param twoPanes wide windows show the list and the detail side by side; the decision is taken here, not in the
 * screens. The detail of the right pane is then the [Route.Detail] above [Route.Explore] (observation 8).
 * @param windowWidth sizes the list pane ([panePreferredWidth]).
 * @param favoritesRequest each increment (price-drop notification) opens the favorites.
 */
@OptIn(
    ExperimentalSerializationApi::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3AdaptiveApi::class
)
@Composable
fun AppNavigation(
    twoPanes: Boolean,
    windowWidth: Dp,
    favoritesRequest: Int,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backStack = rememberNavBackStack(
        configuration = SavedStateConfiguration {
            serializersModule = SerializersModule {
                polymorphic(NavKey::class) { subclassesOfSealed<Route>() }
            }
        },
        Route.Explore
    )
    // Resolved here, outside the NavDisplay, so it is the one of the activity (shared with App), not one per entry.
    val exploreViewModel = koinViewModel<ExploreViewModel>()
    val navigator = remember(backStack) { Navigator(backStack) }
    val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()
    val fuel = exploreState.filters.fuel

    LaunchedEffect(favoritesRequest) {
        if (favoritesRequest > 0) navigator.showOnlyOverExplore(Route.Favorites)
    }
    val paneId = exploreState.selection.paneDetailId(detailInSheet = !twoPanes)
    val sceneStrategy = rememberPaneScenes(navigator, paneId, twoPanes, windowWidth)

    val animatedScopeDecorator = rememberAnimatedScopeDecorator()
    // The map the route hands over to the right pane when there are two (see toolEntries).
    val routeMap = remember { mutableStateOf<(@Composable (Modifier) -> Unit)?>(null) }
    val openTool: (Tool) -> Unit = { tool ->
        when (tool) {
            Tool.ROUTE -> navigator.push(Route.RoutePlanner(fuel))
            Tool.REFUELS -> navigator.push(Route.Garage)
            Tool.FAVORITES -> navigator.push(Route.Favorites)
        }
    }
    val features = koinInject<PlatformFeatures>()
    val host = ExploreHost(
        exploreViewModel,
        onOpenSettings,
        openTool,
        onEditProfile = { id -> navigator.push(Route.ProfileEditor(id)) },
        showMap = features.stationMaps
    )

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavDisplay(
                backStack = backStack,
                onBack = { navigator.backClearingPane { exploreViewModel.onEvent(ExploreEvent.SelectionCleared) } },
                sceneStrategies = listOf(sceneStrategy),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                    animatedScopeDecorator
                ),
                entryProvider = entryProvider {
                    exploreEntries(navigator, host, twoPanes, features.stationMaps)
                    toolEntries(navigator, twoPanes, routeMap, features.stationMaps)
                    garageEntries(navigator)
                }
            )
        }
    }
}

/** What the back stack lets screens do. */
internal class Navigator(private val backStack: NavBackStack<NavKey>) {
    fun push(route: Route) {
        backStack.add(route)
    }

    /** Like a "single top" destination: nothing happens if it is already the one on screen. */
    fun pushOnce(route: Route) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun back() {
        backStack.removeLastOrNull()
    }

    /** Puts the back stack where the Explore selection asks for it ([paneStackFor]). */
    fun followSelection(paneId: String?, twoPanes: Boolean) {
        val target = paneStackFor(backStack.toList(), paneId, twoPanes)
        if (target == backStack.toList()) return
        while (backStack.size > 1) backStack.removeLastOrNull()
        target.drop(1).forEach { backStack.add(it) }
    }

    /**
     * The system "back": leaving the pane's detail also clears the selection ([clearSelection]), or following the
     * selection would put the detail back.
     */
    fun backClearingPane(clearSelection: () -> Unit) {
        val leavingPaneDetail = showsPaneDetail()
        back()
        if (leavingPaneDetail) clearSelection()
    }

    /** Whether the screen on top is the detail of the right pane: the one entry right above Explore. */
    fun showsPaneDetail(): Boolean = backStack.size == 2 && backStack.lastOrNull() is Route.Detail

    /** Opens [detail] from a list pane: beside it with two panes, replacing the one there ([detailOverList]). */
    fun showDetail(detail: Route.Detail, twoPanes: Boolean) {
        // Same size = the detail beside the list is replaced.
        if (detailOverList(backStack.toList(), detail, twoPanes).size == backStack.size) backStack.removeLastOrNull()
        backStack.add(detail)
    }

    /** Goes back to the start and puts [route] on top of it. */
    fun showOnlyOverExplore(route: Route) {
        while (backStack.size > 1) backStack.removeLastOrNull()
        if (backStack.lastOrNull() != route) backStack.add(route)
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun EntryProviderScope<NavKey>.exploreEntries(
    navigator: Navigator,
    host: ExploreHost,
    twoPanes: Boolean,
    showMap: Boolean
) {
    // With two panes Explore is the list pane; without a selection the detail pane shows the placeholder.
    entry<Route.Explore>(metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { NoStationSelected() })) {
        val animatedScope = LocalNavAnimatedContentScope.current
        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides animatedScope) {
            host.ListPane(detailInSheet = !twoPanes)
        }
    }
    entry<Route.Detail>(metadata = fastFade() + ListDetailSceneStrategy.detailPane()) { route ->
        // The pane's detail follows the Explore selection: it has no back button and its links select in Explore.
        val inPane = twoPanes && navigator.showsPaneDetail()
        DetailScreen(
            viewModel = koinViewModel<StationDetailViewModel>(key = "${route.stationId}/${route.fuel}") {
                parametersOf(route.stationId, route.fuel)
            },
            stationId = route.stationId,
            onBack = if (inPane) null else navigator::back,
            onStationClick = {
                if (inPane) host.viewModel.onEvent(ExploreEvent.DetailOpened(it)) else navigator.push(Route.Detail(it))
            },
            showMap = showMap
        )
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun EntryProviderScope<NavKey>.toolEntries(
    navigator: Navigator,
    twoPanes: Boolean,
    routeMap: MutableState<(@Composable (Modifier) -> Unit)?>,
    showMap: Boolean
) {
    // With two panes the route is the list pane and the detail of a station opens beside it; until one is open the
    // right pane shows the route map, which the list hands over (in a narrow list pane it would be cramped).
    val routeList = ListDetailSceneStrategy.listPane(
        detailPlaceholder = { routeMap.value?.invoke(Modifier.fillMaxSize()) ?: NoStationSelected() }
    )
    entry<Route.RoutePlanner>(metadata = routeList) { route ->
        RouteScreen(
            viewModel = koinViewModel<RouteViewModel> { parametersOf(route.fuel) },
            onStationClick = { id, fuel -> navigator.showDetail(Route.Detail(id, fuel), twoPanes) },
            onBack = navigator::back,
            showMap = showMap,
            mapElsewhere = if (twoPanes) { content -> routeMap.value = content } else null
        )
    }
    entry<Route.Favorites> {
        FavoritesScreen(
            viewModel = koinViewModel<FavoritesViewModel>(),
            alerts = rememberAlertsControl(),
            onStationClick = { id, fuel -> navigator.push(Route.Detail(id, fuel)) },
            onBack = navigator::back
        )
    }
}

private fun EntryProviderScope<NavKey>.garageEntries(navigator: Navigator) {
    entry<Route.Garage> {
        GarageScreen(
            viewModel = koinViewModel<GarageViewModel>(),
            onEdit = { id -> navigator.pushOnce(Route.ProfileEditor(id)) },
            onViewRefuels = { navigator.push(Route.Refuels) },
            onBack = navigator::back
        )
    }
    entry<Route.Refuels> {
        RefuelsScreen(viewModel = koinViewModel<RefuelsViewModel>(), onBack = navigator::back)
    }
    entry<Route.ProfileEditor> { route ->
        ProfileEditorScreen(
            viewModel = koinViewModel<ProfileEditorViewModel>(
                parameters = { parametersOf(route.profileId) }
            ),
            onBack = navigator::back
        )
    }
}

/** Gives every entry the animated scope of its NavDisplay transition (for shared elements inside the entries). */
@Composable
private fun rememberAnimatedScopeDecorator(): NavEntryDecorator<NavKey> = remember {
    NavEntryDecorator { entry ->
        CompositionLocalProvider(
            LocalNavAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current
        ) { entry.Content() }
    }
}

/**
 * The list-detail scenes, and the back stack kept on the Explore selection: with two panes the selected station's
 * detail ([paneId]) is an entry, so "back" closes it; with one pane it leaves the stack and the sheet shows it.
 * Rotating moves it from one to the other.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun rememberPaneScenes(
    navigator: Navigator,
    paneId: String?,
    twoPanes: Boolean,
    windowWidth: Dp
): ListDetailSceneStrategy<NavKey> {
    LaunchedEffect(twoPanes, paneId) { navigator.followSelection(paneId, twoPanes) }
    return rememberListDetailSceneStrategy(
        directive = remember(twoPanes, windowWidth) { paneDirective(twoPanes, windowWidth) }
    )
}

/** Gap between the list and the detail pane. */
private val PANE_SPACER = 16.dp

/**
 * Our own threshold ([twoPanes], decided in App) instead of the library's size classes. PaneScaffoldDirective has no
 * copy(), so it is built whole; the list gets [panePreferredWidth] and the detail the rest.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun paneDirective(twoPanes: Boolean, windowWidth: Dp) = PaneScaffoldDirective(
    maxHorizontalPartitions = if (twoPanes) 2 else 1,
    horizontalPartitionSpacerSize = if (twoPanes) PANE_SPACER else 0.dp,
    maxVerticalPartitions = 1,
    verticalPartitionSpacerSize = 0.dp,
    defaultPanePreferredWidth = panePreferredWidth(windowWidth.value, PANE_SPACER.value).dp,
    excludedBounds = emptyList()
)

/** The detail fades quickly: it is a continuation of the list, not a new screen. */
private fun fastFade(): Map<String, Any> {
    val spec: AnimatedContentTransitionScope<*>.() -> ContentTransform =
        { fadeIn(tween(DETAIL_FADE_MS)) togetherWith fadeOut(tween(DETAIL_FADE_MS)) }
    return NavDisplay.transitionSpec(spec) + NavDisplay.popTransitionSpec(spec) +
        NavDisplay.predictivePopTransitionSpec { spec() }
}

private const val DETAIL_FADE_MS = 150
