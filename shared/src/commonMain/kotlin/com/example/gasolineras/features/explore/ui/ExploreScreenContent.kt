// One private composable per layer of the screen (map, header, overlays, sheet, list panel, controls, dialogs).
@file:Suppress("TooManyFunctions")

package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.priceLevel
import com.example.gasolineras.core.platform.HandleBack
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.components.BottomSheet3Anclajes
import com.example.gasolineras.core.theme.components.ExpressiveFabMenu
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.MenuScrim
import com.example.gasolineras.core.theme.components.SharedScope
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.core.ui.components.FuelRow
import com.example.gasolineras.core.ui.components.ProfileChangesBar
import com.example.gasolineras.core.ui.components.ProfileSelectorSheet
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.explore.domain.effectiveCenter
import com.example.gasolineras.features.explore.domain.isNewArea
import com.example.gasolineras.features.explore.ui.components.SearchAreaPill
import com.example.gasolineras.features.explore.ui.components.SearchWithPanel
import com.example.gasolineras.features.explore.ui.components.StationsSheetContent
import com.example.gasolineras.features.explore.ui.components.blockTouches
import com.example.gasolineras.features.explore.ui.components.loadIconCrossfade
import com.example.gasolineras.features.explore.ui.components.rememberLoadVisible
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.location_center
import com.example.gasolineras.resources.location_searching_description
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Layers, from the back: the map, the search header, the "unsaved changes" bar and the area pill, the sheet with the list
 * or the detail, and the floating controls above it all.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExploreScreenContent(
    state: ExploreUiState,
    screen: ExploreScreenState,
    sheetState: AnchoredDraggableState<SheetAnchor>,
    actions: ExploreActions,
    areaLoadVisible: Boolean,
    detail: StationDetailSlot,
    navigation: ExploreNavigation,
    showMap: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val panelOpen = screen.panelOpen(state.search)
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerBorder = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp + screen.headerHeight
    val selectedId = state.selection.id
    val selectionInResults = remember(state.results, selectedId) {
        selectedId != null && state.results.any { it.station.id == selectedId }
    }
    val showingCard = selectionInResults && !state.selection.detailOpen
    // With a selected station the peek grows to its card (like Google Maps): nothing is cut off.
    val peekHeight = HANDLE_HEIGHT + navInset +
        if (showingCard && screen.selectionCardHeight > 0.dp) screen.selectionCardHeight else screen.summaryHeight

    HandleBack(active = actions.nextBackStep() != BackStep.NONE) { actions.stepBack() }

    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val totalHeightPx = with(density) { maxHeight.toPx() }
        // Gap covered by the sheet at the anchor it is heading to (changes per anchor, not per frame). EXPANDED
        // counts as HALF: it leaves almost no map and would take center and scale to the extreme.
        val mapLower by remember(totalHeightPx, peekHeight) {
            derivedStateOf {
                val a = sheetState.anchors
                val destination =
                    if (sheetState.targetValue == SheetAnchor.EXPANDED) SheetAnchor.HALF else sheetState.targetValue
                if (a.size == 0) {
                    peekHeight
                } else {
                    with(density) { coveredHeightPx(totalHeightPx, a.positionOf(destination)).toDp() }
                }
            }
        }
        val layout = ExploreLayout(maxHeight, totalHeightPx, navInset, headerBorder, peekHeight, mapLower)

        if (showMap) ExploreMapLayer(state, screen, actions, layout)
        ExploreHeader(state, screen, actions, panelOpen)
        ExploreOverlays(state, screen, actions, layout, panelOpen, areaLoadVisible)
        if (showMap) {
            ExploreSheet(state, screen, sheetState, actions, layout, detail)
        } else {
            ExploreListPanel(state, screen, actions, layout, detail)
        }
        ExploreControls(
            screen, sheetState, actions, navigation, layout,
            requestingLocation = state.location is LocationState.Requesting,
            followSheet = showMap
        )
    }
    ExploreDialogs(state, screen, actions, navigation)
}

/** The base canvas: the continuous full-screen map, and a veil under the status bar. */
@Composable
private fun BoxScope.ExploreMapLayer(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout
) {
    val position = state.location as? LocationState.Available
    val points = remember(state.results, state.cheapPrice, state.expensivePrice) {
        state.results.mapNotNull { item ->
            val station = item.station
            val lat = station.latitude ?: return@mapNotNull null
            val lon = station.longitude ?: return@mapNotNull null
            MapPoint(
                id = station.id,
                lat = lat,
                lon = lon,
                label = formatDecimal(item.price, PRICE_DECIMALS),
                level = priceLevel(item.price, state.cheapPrice, state.expensivePrice),
                brand = station.brand,
                price = item.price
            )
        }
    }
    LaunchedEffect(points.isNotEmpty()) {
        if (points.isNotEmpty()) screen.initialFramingDone = true
    }
    StationsMap(
        points = points,
        user = position?.let { it.latitude to it.longitude },
        route = emptyList(),
        selectedItem = state.selection.id,
        onPointClick = actions::selectPin,
        // Only when the first data (or the location) arrives: filters and search do not re-frame.
        framingKey = Pair(position != null, screen.initialFramingDone),
        contentPadding = PaddingValues(top = layout.headerBorder + 8.dp, bottom = layout.mapLower),
        onCameraMovedByUser = { camera ->
            screen.pendingArea = camera.takeIf { isNewArea(effectiveCenter(state.location, state.area), it) }
        },
        cameraRequest = screen.cameraRequest,
        modifier = Modifier.fillMaxSize()
    )
    // Veil under the status bar: without it, time and icons get lost over the map and the pills.
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp)
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), Color.Transparent)
                )
            )
    )
}

/** The floating controls on top: the search field (which becomes the suggestions panel) and the fuel selector. */
@Composable
private fun BoxScope.ExploreHeader(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    panelOpen: Boolean
) {
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            // Open or closing, above the sheet; otherwise the menu scrim must cover it.
            .zIndex(if (panelOpen || screen.grownContainer) 1f else 0f)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box {
            // Closed-state layer: gap for the search field and chips. Only the search row and the chips are measured,
            // which do not change when the panel opens: the container grows above without moving the map or the sheet
            // anchors.
            Column {
                Spacer(Modifier.height(screen.searchHeight + 8.dp))
                val chipsAlpha by animateFloatAsState(if (panelOpen) 0f else 1f, motion.fastEffectsSpec())
                Box(
                    Modifier
                        .onSizeChanged { if (!panelOpen) screen.chipsHeight = with(density) { it.height.toDp() } }
                        .graphicsLayer { alpha = chipsAlpha }
                        // Hidden under the panel: neither touches nor TalkBack.
                        .then(if (panelOpen) Modifier.clearAndSetSemantics {}.blockTouches() else Modifier)
                ) {
                    FuelRow(
                        selectedItem = state.filters.fuel,
                        onChange = {
                            actions.haptics.selection()
                            actions.onEvent(ExploreEvent.FuelSelected(it))
                        }
                    )
                }
            }

            // Opening the panel carries no haptic: the keyboard causes it.
            SearchWithPanel(
                panelOpen = panelOpen,
                search = state.search,
                onSearchChange = { actions.onEvent(ExploreEvent.SearchChanged(it)) },
                onSearch = actions::searchWithKeyboard,
                onFocus = { screen.focusedSearch = it },
                activeFilters = state.activeFilters,
                onFilters = { screen.showFilters = true },
                onRowHeight = { px ->
                    screen.searchRowHeightPx = px
                    if (!panelOpen) screen.searchHeight = with(density) { px.toDp() }
                },
                onContainerHeight = { screen.containerHeightPx = it },
                profile = state.profiles?.active,
                modifiedProfile = state.profiles != null && state.profileModified,
                onProfile = { screen.showProfileSelector = true },
                suggestions = state.suggestions,
                fuel = state.filters.fuel,
                onBrand = { brand ->
                    actions.pickSuggestion { actions.onEvent(ExploreEvent.BrandSuggestionPicked(brand)) }
                },
                onStation = { id -> actions.pickSuggestion { actions.openDetail(id) } },
                onPlace = actions::pickPlace
            )
        }

        // With the panel open it would fall under it, above the sheet. During "Search this area" the load is already
        // seen in the pill.
        AnimatedVisibility(visible = state.updating && !panelOpen && !screen.searchingArea) {
            LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
        }
    }
}

/**
 * "Unsaved changes" bar and "Search this area" pill: overlays outside the measured header so as not to alter its height.
 * If they coincide, the bar goes on top and the pill drops by its height plus 8 dp.
 */
@Composable
private fun BoxScope.ExploreOverlays(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    panelOpen: Boolean,
    areaLoadVisible: Boolean
) {
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    val profiles = state.profiles
    val pillMargin by animateDpAsState(
        if (state.updating && !screen.searchingArea && !panelOpen) 8.dp else 0.dp,
        motion.fastSpatialSpec()
    )
    val barVisible = profiles != null && state.profileModified && !panelOpen
    var barHeight by remember { mutableStateOf(48.dp) }
    val barGap by animateDpAsState(if (barVisible) barHeight + 8.dp else 0.dp, motion.fastSpatialSpec())
    if (profiles != null) {
        ProfileChangesBar(
            visible = barVisible,
            active = profiles.active,
            others = profiles.items.filter { it.id != profiles.activeId },
            // The active profile does not change: it is enough to apply it again (without writing to disk).
            onRestore = { actions.onEvent(ExploreEvent.ProfileRestored) },
            onRefresh = { id -> actions.onEvent(ExploreEvent.SavedToProfile(id)) },
            onSaveAsNew = { name, type -> actions.onEvent(ExploreEvent.SavedAsNewProfile(name, type)) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = layout.headerBorder + 8.dp)
                .offset { IntOffset(0, pillMargin.roundToPx()) }
                // Hidden it only measures the accessibility notice (1 dp): it does not count as the bar height.
                .onSizeChanged { if (barVisible && it.height > 0) barHeight = with(density) { it.height.toDp() } }
        )
    }
    AnimatedVisibility(
        visible = (screen.pendingArea != null || screen.searchingArea) && !panelOpen,
        enter = motion.popIn(),
        exit = fadeOut(motion.fastEffectsSpec()),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = layout.headerBorder + 8.dp)
            // Read in layout: the animated gap does not recompose the screen.
            .offset { IntOffset(0, (pillMargin + barGap).roundToPx()) }
    ) {
        SearchAreaPill(
            // Without a pending area the pill can only be leaving: it goes compact, without unfolding the text again
            // while it fades.
            compact = screen.searchingArea || screen.pendingArea == null,
            loading = areaLoadVisible,
            onClick = actions::searchPendingArea
        )
    }
}

/** The 3-anchor sheet (Peek / 50 % / 100 %): the list of stations or the detail of one. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.ExploreSheet(
    state: ExploreUiState,
    screen: ExploreScreenState,
    sheetState: AnchoredDraggableState<SheetAnchor>,
    actions: ExploreActions,
    layout: ExploreLayout,
    detail: StationDetailSlot
) {
    val motion = MaterialTheme.motionScheme
    BottomSheet3Anclajes(
        state = sheetState,
        totalHeight = layout.totalHeight,
        peekHeight = layout.peekHeight,
        topBarHeight = layout.headerBorder + 8.dp,
        animationSpec = motion.defaultSpatialSpec(),
        modifier = Modifier.align(Alignment.BottomCenter)
    ) {
        ExploreSheetBody(state, screen, actions, layout, detail)
    }
}

/** What the sheet (or, without a map, the screen) shows: the list of stations or the detail of one. */
@Composable
private fun ExploreSheetBody(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    detail: StationDetailSlot
) {
    val motion = MaterialTheme.motionScheme
    val currentMinute = rememberCurrentMinute()
    // The destination is a snapshot of the state: the outgoing list keeps the card it had. If it read the
    // selection live, when opening the detail from a row it would switch to "card selected" while leaving and the
    // morph would start from there, not from the tapped row. With two panes the detail is not in the sheet: it
    // keeps the list (or the card of a pin).
    val selection = state.selection
    val sheetView: SheetView = selection.sheetDetailId(actions.detailInSheet)
        ?.let { SheetView.Detail(it) } ?: SheetView.StationList(selection.cardId())
    // Own layout: the morph overlay stays inside the sheet (under search field, FAB and scrim).
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        val transitionValue = this
        AnimatedContent(
            targetState = sheetView,
            // Choosing another pin or "View" inside the detail does not transform the container.
            contentKey = { it is SheetView.Detail },
            transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) }
        ) { view ->
            val scope = remember(transitionValue, this) { SharedScope(transitionValue, this) }
            CompositionLocalProvider(LocalSheetAnimatedScope provides scope) {
                if (view is SheetView.Detail) {
                    val closeDetail = { actions.onEvent(ExploreEvent.DetailClosed) }
                    detail(
                        view.id,
                        closeDetail,
                        { id -> actions.onEvent(ExploreEvent.DetailOpened(id)) },
                        // Also if the detail cannot be painted (e.g. after process death, before the data arrives):
                        // better the list than a blank sheet.
                        closeDetail,
                        Modifier.fillMaxSize()
                    )
                } else {
                    StationsSheetContent(
                        state = state,
                        // Its own destination's, even if null: reading the selection live would let the outgoing
                        // list change while it leaves.
                        selectedId = (view as? SheetView.StationList)?.selection,
                        currentMinute = currentMinute,
                        onViewDetail = actions::openDetail,
                        onDirections = actions.openDirections,
                        onUnmark = { actions.onEvent(ExploreEvent.SelectionCleared) },
                        onSortOrderChange = {
                            actions.haptics.selection()
                            actions.onEvent(ExploreEvent.SortOrderSelected(it))
                        },
                        onStationClick = actions::openDetail,
                        onViewAll = { actions.onEvent(ExploreEvent.RadiusSelected(null)) },
                        onClearFilters = { actions.onEvent(ExploreEvent.FiltersCleared) },
                        onRetry = { actions.onEvent(ExploreEvent.ReloadRequested(force = true)) },
                        onCardHeight = { screen.selectionCardHeight = it },
                        onSummaryHeight = { screen.summaryHeight = maxOf(SUMMARY_HEIGHT, it) },
                        navInset = layout.navInset
                    )
                }
            }
        }
    }
}

/** Without a map (web, R5-D2): the list, or the detail on a phone, fills the screen under the header. */
@Composable
private fun ExploreListPanel(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    detail: StationDetailSlot
) {
    Box(Modifier.fillMaxSize().padding(top = layout.headerBorder + 8.dp)) {
        ExploreSheetBody(state, screen, actions, layout, detail)
    }
}

/** Scrim, location button, tools menu and snackbar: above the sheet and following its top edge. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.ExploreControls(
    screen: ExploreScreenState,
    sheetState: AnchoredDraggableState<SheetAnchor>,
    actions: ExploreActions,
    navigation: ExploreNavigation,
    layout: ExploreLayout,
    requestingLocation: Boolean,
    followSheet: Boolean
) {
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    MenuScrim(visible = screen.fabMenuExpanded, onClose = { screen.fabMenuExpanded = false })

    // Menu ceiling: the status bar (not the header, which with the menu open is under the scrim).
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val menuCeilingPx = with(density) { (statusBarTop + 8.dp).toPx() }
    val insetNavPx = with(density) { layout.navInset.roundToPx() }
    // Last measured height of the controls block (does not go back to 0 when hidden); only read in layout, from the
    // snackbar.
    var controlsHeightPx by remember { mutableIntStateOf(0) }
    // Above HALF the controls hide (like the location button in Google Maps).
    // Without a sheet (no map) they are always there.
    val controlsVisible by remember(followSheet) {
        derivedStateOf {
            val a = sheetState.anchors
            !followSheet ||
                (a.size > 0 && !sheetState.offset.isNaN() && sheetState.offset >= a.positionOf(SheetAnchor.HALF) - 1f)
        }
    }
    AnimatedVisibility(
        visible = controlsVisible || screen.fabMenuExpanded,
        enter = motion.popIn(),
        exit = fadeOut(motion.fastEffectsSpec()),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            // Read in the layout phase: following the sheet does not recompose on every frame.
            .offset {
                val y = sheetState.offset
                if (y.isNaN()) IntOffset.Zero else IntOffset(0, (y - layout.totalHeightPx).roundToInt())
            }
            // The internal scroll of the menu only activates if it exceeds maxHeight: it is limited to the gap between
            // the status bar and the sheet edge. At HALF the 5 items fit; on very short screens the menu scrolls
            // instead of moving the sheet.
            .layout { measurable, c ->
                val y = sheetState.offset
                val disp = if (y.isNaN()) c.maxHeight else (y - menuCeilingPx).roundToInt().coerceIn(0, c.maxHeight)
                val p = measurable.measure(c.copy(minHeight = minOf(c.minHeight, disp), maxHeight = disp))
                layout(p.width, p.height) { p.place(0, 0) }
            }
            // No own padding: FloatingActionButtonMenu already leaves 16 dp on the right and under the FAB.
            .onSizeChanged { controlsHeightPx = it.height }
    ) {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AnimatedVisibility(
                visible = !screen.fabMenuExpanded,
                enter = motion.popIn(),
                exit = fadeOut(motion.fastEffectsSpec())
            ) {
                RecenterButton(loading = requestingLocation, onClick = actions::recenter)
            }
            ToolsMenu(screen, navigation)
        }
    }

    // Follows the sheet edge above the controls; with them hidden (sheet above HALF) it drops to the foot of the screen,
    // over the list, instead of sticking to the header. Visibility is checked here because, hidden, the AnimatedVisibility
    // stops measuring and controlsHeightPx keeps the last height (does not go back to 0). Read in layout: no
    // recomposition.
    SnackbarHost(
        hostState = actions.snackbar,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset {
                val y = sheetState.offset
                val visibleOnes = controlsVisible || screen.fabMenuExpanded
                if (y.isNaN() || !visibleOnes || controlsHeightPx == 0) {
                    IntOffset(0, -insetNavPx)
                } else {
                    IntOffset(0, (y - layout.totalHeightPx).roundToInt() - controlsHeightPx)
                }
            }
            .padding(bottom = 8.dp)
    )
}

/** The location button: the icon becomes the indicator while the position is requested. */
@Composable
private fun RecenterButton(loading: Boolean, onClick: () -> Unit) {
    val loadingLocation by rememberLoadVisible(loading)
    SmallFloatingActionButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        // Same margin the menu applies to the FAB, so they stay aligned.
        modifier = Modifier.padding(end = 16.dp).floatingGlass(MaterialTheme.shapes.medium)
    ) {
        // Same button: the icon transforms into the indicator while the location is requested and goes back along the
        // inverse path.
        val expressive = remember { MotionScheme.expressive() }
        val searchingLocation = stringResource(Res.string.location_searching_description)
        AnimatedContent(
            targetState = loadingLocation,
            transitionSpec = { loadIconCrossfade(expressive) },
            contentAlignment = Alignment.Center
        ) { isLoading ->
            if (isLoading) {
                LoadingIndicator(Modifier.size(24.dp).semantics { contentDescription = searchingLocation })
            } else {
                Icon(AppIcons.MyLocation, contentDescription = stringResource(Res.string.location_center))
            }
        }
    }
}

@Composable
private fun ToolsMenu(screen: ExploreScreenState, navigation: ExploreNavigation) {
    // Each action closes the menu before navigating.
    fun action(f: () -> Unit): () -> Unit = {
        screen.fabMenuExpanded = false
        f()
    }
    ExpressiveFabMenu(
        expanded = screen.fabMenuExpanded,
        onExpandedChange = { open -> screen.fabMenuExpanded = open },
        onGarage = action(navigation.onGarage),
        onRouteMode = action(navigation.onRouteMode),
        onFavorites = action(navigation.onFavorites),
        onLpg = action { navigation.onTool(Tool.LPG) },
        onSettings = action { navigation.onOpenSettings() }
    )
}

/** The filters sheet and the profile selector. */
@Composable
private fun ExploreDialogs(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    navigation: ExploreNavigation
) {
    val haptics = actions.haptics
    if (screen.showFilters) {
        FiltersSheet(
            filters = state.filters,
            availableBrands = state.availableBrands,
            locationAvailable = state.location is LocationState.Available,
            onRadiusChange = {
                haptics.selection()
                actions.onEvent(ExploreEvent.RadiusSelected(it))
            },
            onMaxPriceChange = {
                if (it != state.filters.maxPrice) haptics.step()
                actions.onEvent(ExploreEvent.MaxPriceChanged(it))
            },
            onOnly24hChange = {
                haptics.toggle(it)
                actions.onEvent(ExploreEvent.Only24hChanged(it))
            },
            onBrandToggle = { brand ->
                haptics.toggle(brand !in state.filters.brands)
                actions.onEvent(ExploreEvent.BrandToggled(brand))
            },
            onClear = { actions.onEvent(ExploreEvent.FiltersCleared) },
            onClose = { screen.showFilters = false }
        )
    }
    val profiles = state.profiles
    if (screen.showProfileSelector && profiles != null) {
        ProfileSelectorSheet(
            profiles = profiles,
            onPick = { actions.onEvent(ExploreEvent.ProfileActivated(it)) },
            onEdit = { navigation.onEditProfile(it) },
            onAdd = { navigation.onEditProfile(null) },
            onClose = { screen.showProfileSelector = false }
        )
    }
}

private const val PRICE_DECIMALS = 3

private fun MotionScheme.popIn(): EnterTransition =
    fadeIn(fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = fastSpatialSpec())
