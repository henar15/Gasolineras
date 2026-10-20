package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.isModified
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.domain.preferencesOf
import com.example.gasolineras.core.domain.tankCost
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.platform.CameraRequest
import com.example.gasolineras.core.platform.HandleBack
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.platform.rememberBrowser
import com.example.gasolineras.core.platform.rememberLocationService
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.LocalHighContrast
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.BottomSheet3Anclajes
import com.example.gasolineras.core.theme.components.ConnectedButtons
import com.example.gasolineras.core.theme.components.ExpressiveFabMenu
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.MenuScrim
import com.example.gasolineras.core.theme.components.SharedScope
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.navigationScope
import com.example.gasolineras.core.theme.components.rememberBottomSheet3AnchorsState
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.theme.components.sharedItem
import com.example.gasolineras.core.theme.components.sharedLimits
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.FuelChip
import com.example.gasolineras.core.ui.components.FuelRow
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.PriceLevel
import com.example.gasolineras.core.ui.components.PricePill
import com.example.gasolineras.core.ui.components.ProfileChangesBar
import com.example.gasolineras.core.ui.components.ProfileChip
import com.example.gasolineras.core.ui.components.ProfileSelectorSheet
import com.example.gasolineras.core.ui.components.priceLevel
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.SummaryScope
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatEuros
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.resultsSummary
import com.example.gasolineras.core.utils.shortOpeningText
import com.example.gasolineras.core.utils.spokenDistance
import com.example.gasolineras.core.utils.spokenPrice
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.ui.StationDetailContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.features.explore.domain.effectiveCenter
import com.example.gasolineras.features.explore.domain.isNewArea
import com.example.gasolineras.features.explore.domain.Suggestions
import com.example.gasolineras.features.explore.domain.MIN_SUGGESTION_CHARS
import com.example.gasolineras.features.explore.ui.components.StationsSheetContent
import com.example.gasolineras.features.explore.ui.components.rememberLoadVisible
import com.example.gasolineras.features.explore.ui.components.loadIconCrossfade
import com.example.gasolineras.features.explore.ui.components.STARTUP_LOAD_WINDOW_MS
import com.example.gasolineras.features.explore.ui.components.SearchWithPanel
import com.example.gasolineras.features.explore.ui.components.SearchAreaPill
import com.example.gasolineras.features.explore.ui.components.blockTouches

enum class Tool(val title: String) {
    ROUTE("Gasolineras en mi ruta"),
    LPG("¿Me conviene el GLP?"),
    REFUELS("Mis repostajes"),
    FAVORITES("Favoritas y alertas")
}

/** Sheet handle: 10 dp + 4 dp + 10 dp. */
internal val HANDLE_HEIGHT = 24.dp
/** Minimum height of the summary header (summary + order buttons); it is measured and grows until it fits. */
internal val SUMMARY_HEIGHT = 72.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    history: HistoryRepository? = null,
    favorites: FavoritesRepository? = null,
    /** Only used in two-pane mode (detailInSheet = false): opens the detail in the right pane. */
    onStationClick: (String) -> Unit,
    /** true (mobile): the detail opens inside the sheet. false (two panes): it is delegated to [onStationClick]. */
    detailInSheet: Boolean = true,
    onOpenSettings: () -> Unit,
    onTool: (Tool) -> Unit = {},
    onGarage: () -> Unit = { onTool(Tool.REFUELS) },
    onRouteMode: () -> Unit = { onTool(Tool.ROUTE) },
    onFavorites: () -> Unit = { onTool(Tool.FAVORITES) },
    /** null = new profile. */
    onEditProfile: (id: String?) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resets = state.resetCount
    val search = state.search
    val suggestions = state.suggestions
    val profiles = state.profiles
    val onEvent = viewModel::onEvent
    val focusManager = LocalFocusManager.current
    var focusedSearch by remember { mutableStateOf(false) }
    // Replaces the chips while typing; closes with empty text or without focus.
    val panelOpen = focusedSearch && search.trim().length >= MIN_SUGGESTION_CHARS
    val locationService = rememberLocationService()
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val browser = rememberBrowser()

    var mapSelection by rememberSaveable { mutableStateOf<String?>(null) }
    var viewFullDetail by rememberSaveable { mutableStateOf(false) }
    // Without saveable: on recreation (rotation) the menu starts closed.
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showProfileSelector by rememberSaveable { mutableStateOf(false) }
    val modifiedProfile = profiles != null && state.profileModified
    // Search field and chips are measured separately (not their container): the suggestions panel takes the place of
    // the chips, but neither its size nor its animation must move the map or the anchors.
    var searchHeight by remember { mutableStateOf(56.dp) }
    var chipsHeight by remember { mutableStateOf(76.dp) }
    val headerHeight = searchHeight + 8.dp + chipsHeight
    var selectionCardHeight by remember { mutableStateOf(0.dp) }
    // Measured height of the list-mode header; never below SUMMARY_HEIGHT so the peek does not change with the normal
    // font. It keeps the last value when hidden (it is measured again on return).
    var summaryHeight by remember { mutableStateOf(SUMMARY_HEIGHT) }
    // Each new id moves the camera once (without saveable: not repeated on recreation).
    var cameraRequest by remember { mutableStateOf<CameraRequest?>(null) }
    fun requestCamera(point: GeoCoordinate? = null, framePoints: Boolean = false) {
        cameraRequest = CameraRequest((cameraRequest?.id ?: 0) + 1, point, framePoints)
    }
    // The framing of all the points happens once when the first ones arrive; filters do not re-frame.
    var initialFramingDone by rememberSaveable { mutableStateOf(false) }
    // Camera center after a gesture, if it is far enough from the current search center.
    var pendingArea by remember { mutableStateOf<GeoCoordinate?>(null) }
    // After tapping "Search this area": the pill stays visible (compact, with an indicator) until the load it causes
    // finishes. pendingArea is already null at that point.
    var searchingArea by remember { mutableStateOf(false) }
    // The load in progress was requested by the pill: its haptic is given by the pill, not by the general notices.
    var areaLoad by remember { mutableStateOf(false) }
    // Height of the search container versus its row: if it is larger, the panel is open or closing and the header
    // must stay above the sheet.
    var containerHeightPx by remember { mutableIntStateOf(0) }
    var searchRowHeightPx by remember { mutableIntStateOf(0) }
    val grownContainer by remember { derivedStateOf { containerHeightPx > searchRowHeightPx + 1 } }

    // Every profile really applied (change, new preferences or return after a while away) closes the detail,
    // selection, pending area and keyboard. It is compared with the last handled one (saveable, starts at the current
    // value): returning to Explore or rotating does not repeat it. After process death the ViewModel is a different
    // one and its counter does not match the saved one, so the restored detail is also closed.
    var resetHandled by rememberSaveable { mutableIntStateOf(resets) }
    LaunchedEffect(resets) {
        if (resets != resetHandled) {
            resetHandled = resets
            viewFullDetail = false
            mapSelection = null
            pendingArea = null
            searchingArea = false
            focusManager.clearFocus()
        }
    }

    val motion = MaterialTheme.motionScheme
    // Start at HALF: the list of the cheapest answers "where do I fill up?" without touching anything.
    val sheetState = rememberBottomSheet3AnchorsState(
        initialValue = SheetAnchor.HALF,
        animationSpec = motion.defaultSpatialSpec()
    )
    val currentMinute = rememberCurrentMinute()
    LaunchedEffect(currentMinute) { onEvent(ExploreEvent.MinuteChanged(currentMinute)) }

    // The menu does not move the sheet: the FAB stays under the finger and the items grow upwards (above the header
    // if needed, which stays under the scrim).
    fun openMenu() {
        fabMenuExpanded = true
    }

    fun closeMenu() {
        fabMenuExpanded = false
    }

    // Stepped back handling Google Maps style
    HandleBack(active = panelOpen || fabMenuExpanded || viewFullDetail || sheetState.currentValue != SheetAnchor.PEEK || mapSelection != null) {
        when {
            panelOpen -> focusManager.clearFocus()
            fabMenuExpanded -> closeMenu()
            viewFullDetail -> viewFullDetail = false
            sheetState.currentValue == SheetAnchor.EXPANDED -> coroutineScope.launch { sheetState.animateTo(SheetAnchor.HALF) }
            sheetState.currentValue == SheetAnchor.HALF -> coroutineScope.launch { sheetState.animateTo(SheetAnchor.PEEK) }
            mapSelection != null -> mapSelection = null
        }
    }

    fun requestLocationAccess() {
        onEvent(ExploreEvent.LocationRequested)
        locationService.request { onEvent(ExploreEvent.LocationResultReceived(it)) }
    }

    fun openDetail(id: String) {
        if (detailInSheet) {
            mapSelection = id
            viewFullDetail = true
            // At HALF the map with the station and the detail are seen at once (also if it came from EXPANDED).
            coroutineScope.launch {
                if (sheetState.currentValue != SheetAnchor.HALF) sheetState.animateTo(SheetAnchor.HALF)
            }
        } else {
            // Two panes: the detail goes to the right pane. mapSelection is not touched, so that a list row does not
            // replace it with the card (with a pin, the card is already there and stays).
            onStationClick(id)
        }
    }

    fun recenter() {
        haptics.selection()
        pendingArea = null
        if (state.area != null) onEvent(ExploreEvent.BackToMyLocation)
        if (state.location is LocationState.Available) requestCamera() else requestLocationAccess()
    }

    /** The three suggestions close the keyboard and sound the same; each one then does its own thing. */
    fun pickSuggestion(action: () -> Unit) {
        haptics.selection()
        focusManager.clearFocus()
        action()
    }

    fun pickPlace(place: Place) = pickSuggestion {
        // Like "Search this area": the area changes and whatever was selected is no longer valid.
        pendingArea = null
        mapSelection = null
        viewFullDetail = false
        onEvent(ExploreEvent.PlaceSuggestionPicked(place))
        requestCamera(point = place.point)
    }

    /**
     * Keyboard "Search": the text filter is already applied; here the results are also framed. It waits for the state
     * to reflect this text (debounce and reload of all Spain) so as not to frame or notify with the results of the
     * previous search.
     */
    fun searchWithKeyboard() {
        focusManager.clearFocus()
        val text = search.trim()
        if (text.isEmpty()) return
        coroutineScope.launch {
            val ready = withTimeoutOrNull(2_000) {
                viewModel.uiState.first { it.filters.search.trim() == text && !it.loading }
            } ?: viewModel.uiState.value
            if (ready.results.isNotEmpty()) {
                haptics.confirm()
                requestCamera(framePoints = true)
            } else {
                haptics.error()
                snackbar.showSnackbar("Sin resultados para «$text»")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (state.location is LocationState.Unknown) requestLocationAccess()
    }

    val error = state.error
    val hasData = state.date.isNotEmpty()
    val busy = state.updating || state.loading
    // Each load that starts is marked as the pill's or not; the mark is taken at start, so it does not depend on the
    // order in which the effects resume when finishing.
    LaunchedEffect(busy) {
        if (busy) areaLoad = searchingArea
    }

    LaunchedEffect(error, hasData) {
        if (error != null && hasData) {
            if (!areaLoad) haptics.error()
            snackbar.showSnackbar("No se pudieron actualizar los precios")
            onEvent(ExploreEvent.ErrorShown)
        }
    }

    var wasUpdating by remember { mutableStateOf(false) }
    LaunchedEffect(state.updating) {
        if (wasUpdating && !state.updating && state.error == null && !areaLoad) haptics.confirm()
        wasUpdating = state.updating
    }

    val areaLoadVisible = rememberLoadVisible(searchingArea && busy)
    // Only decides the state (when the area search ends); the animation is driven by the specs.
    LaunchedEffect(searchingArea) {
        if (!searchingArea) return@LaunchedEffect
        val busyNow = snapshotFlow { state.updating || state.loading }
        // If the area falls inside what is already downloaded there is no reload: it is only re-filtered.
        val started = withTimeoutOrNull(STARTUP_LOAD_WINDOW_MS) { busyNow.first { it } } != null
        if (started) busyNow.first { !it }
        // Read when finished: the error notice clears it after showing the snackbar.
        val failure = started && state.error != null
        // The indicator, if it got to be seen, fulfills its minimum before the pill leaves.
        snapshotFlow { areaLoadVisible.value }.first { !it }
        if (failure || state.results.isEmpty()) haptics.error() else haptics.confirm()
        searchingArea = false
    }

    val loadingLocation by rememberLoadVisible(state.location is LocationState.Requesting)

    val position = state.location as? LocationState.Available
    val points = remember(state.results, state.cheapPrice, state.expensivePrice) {
        state.results.mapNotNull { item ->
            val g = item.station
            val lat = g.latitude ?: return@mapNotNull null
            val lon = g.longitude ?: return@mapNotNull null
            MapPoint(
                id = g.id,
                lat = lat,
                lon = lon,
                label = formatDecimal(item.price, 3),
                level = priceLevel(item.price, state.cheapPrice, state.expensivePrice),
                brand = g.brand,
                price = item.price
            )
        }
    }

    LaunchedEffect(points.isNotEmpty()) {
        if (points.isNotEmpty()) initialFramingDone = true
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Real bottom edge of the floating header: status bar + top padding + search field and chips.
    val headerBorder = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp + headerHeight
    val selectionInResults = remember(state.results, mapSelection) {
        mapSelection != null && state.results.any { it.station.id == mapSelection }
    }
    // Ghost selection: the station is no longer in the results (e.g. another fuel) and there is no open detail.
    // Without a card or pin, back would spend a step with no effect. It waits until it is not loading so as not to
    // clear it while the data arrives after recreation.
    LaunchedEffect(selectionInResults, viewFullDetail, state.loading) {
        if (mapSelection != null && !selectionInResults && !viewFullDetail && !state.loading) {
            mapSelection = null
        }
    }
    val showingCard = selectionInResults && !viewFullDetail
    // With a selected station the peek grows to its card (like Google Maps): nothing is cut off.
    val peekHeight = HANDLE_HEIGHT + navInset +
        if (showingCard && selectionCardHeight > 0.dp) selectionCardHeight else summaryHeight

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val totalHeight = maxHeight
        val totalHeightPx = with(density) { totalHeight.toPx() }
        // Gap covered by the sheet at the anchor it is heading to (changes per anchor, not per frame). EXPANDED
        // counts as HALF: it leaves almost no map and would take center and scale to the extreme.
        val mapLower by remember(totalHeightPx, peekHeight) {
            derivedStateOf {
                val a = sheetState.anchors
                val destination = if (sheetState.targetValue == SheetAnchor.EXPANDED) SheetAnchor.HALF else sheetState.targetValue
                if (a.size == 0) peekHeight
                else with(density) { (totalHeightPx - a.positionOf(destination)).toDp() }
            }
        }

        // 1. Base canvas: continuous full-screen map
        StationsMap(
            points = points,
            user = position?.let { it.latitude to it.longitude },
            route = emptyList(),
            selectedItem = mapSelection,
            onPointClick = { id ->
                mapSelection = id
                viewFullDetail = false
                haptics.selection()
                coroutineScope.launch { sheetState.animateTo(SheetAnchor.PEEK) }
            },
            // Only when the first data (or the location) arrives: filters and search do not re-frame.
            framingKey = Pair(position != null, initialFramingDone),
            contentPadding = PaddingValues(top = headerBorder + 8.dp, bottom = mapLower),
            onCameraMovedByUser = { camera ->
                pendingArea = camera.takeIf { isNewArea(effectiveCenter(state.location, state.area), it) }
            },
            cameraRequest = cameraRequest,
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

        // 2. Top floating controls: the search field (which becomes the suggestions panel) and, below, the fuel
        // selector.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Open or closing, above the sheet; otherwise the menu scrim must cover it.
                .zIndex(if (panelOpen || grownContainer) 1f else 0f)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box {
                // Closed-state layer: gap for the search field and chips. Only the search row and the chips are
                // measured, which do not change when the panel opens: the container grows above without moving the
                // map or the sheet anchors.
                Column {
                    Spacer(Modifier.height(searchHeight + 8.dp))
                    val chipsAlpha by animateFloatAsState(
                        if (panelOpen) 0f else 1f,
                        motion.fastEffectsSpec()
                    )
                    Box(
                        Modifier
                            .onSizeChanged { if (!panelOpen) chipsHeight = with(density) { it.height.toDp() } }
                            .graphicsLayer { alpha = chipsAlpha }
                            // Hidden under the panel: neither touches nor TalkBack.
                            .then(if (panelOpen) Modifier.clearAndSetSemantics {}.blockTouches() else Modifier)
                    ) {
                        FuelRow(
                            selectedItem = state.filters.fuel,
                            onChange = {
                                haptics.selection()
                                onEvent(ExploreEvent.FuelSelected(it))
                            }
                        )
                    }
                }

                // Opening the panel carries no haptic: the keyboard causes it.
                SearchWithPanel(
                    panelOpen = panelOpen,
                    search = search,
                    onSearchChange = { onEvent(ExploreEvent.SearchChanged(it)) },
                    onSearch = ::searchWithKeyboard,
                    onFocus = { focusedSearch = it },
                    activeFilters = state.activeFilters,
                    onFilters = { showFilters = true },
                    onRowHeight = { px ->
                        searchRowHeightPx = px
                        if (!panelOpen) searchHeight = with(density) { px.toDp() }
                    },
                    onContainerHeight = { containerHeightPx = it },
                    profile = profiles?.active,
                    modifiedProfile = modifiedProfile,
                    onProfile = { showProfileSelector = true },
                    suggestions = suggestions,
                    onBrand = { m -> pickSuggestion { onEvent(ExploreEvent.BrandSuggestionPicked(m)) } },
                    onStation = { id -> pickSuggestion { openDetail(id) } },
                    onPlace = ::pickPlace
                )
            }

            // With the panel open it would fall under it, above the sheet. During "Search this area" the load is
            // already seen in the pill.
            AnimatedVisibility(visible = state.updating && !panelOpen && !searchingArea) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }

        // 3. "Search this area": outside the measured header so as not to alter headerHeight. Under the progress
        // indicator when visible; the gap is animated to avoid jumps.
        val pillMargin by animateDpAsState(
            if (state.updating && !searchingArea && !panelOpen) 8.dp else 0.dp,
            motion.fastSpatialSpec()
        )
        // 3a. "Unsaved changes" bar: same pattern as the pill (overlay, does not touch headerHeight). If they
        // coincide, the bar goes on top and the pill drops by its height plus 8 dp.
        val barVisible = profiles != null && modifiedProfile && !panelOpen
        var barHeight by remember { mutableStateOf(48.dp) }
        val barGap by animateDpAsState(
            if (barVisible) barHeight + 8.dp else 0.dp,
            motion.fastSpatialSpec()
        )
        if (profiles != null) {
            ProfileChangesBar(
                visible = barVisible,
                active = profiles.active,
                others = profiles.items.filter { it.id != profiles.activeId },
                // The active profile does not change: it is enough to apply it again (without writing to disk).
                onRestore = { onEvent(ExploreEvent.ProfileRestored) },
                onRefresh = { id -> onEvent(ExploreEvent.SavedToProfile(id)) },
                onSaveAsNew = { name, type -> onEvent(ExploreEvent.SavedAsNewProfile(name, type)) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = headerBorder + 8.dp)
                    .offset { IntOffset(0, pillMargin.roundToPx()) }
                    // Hidden it only measures the accessibility notice (1 dp): it does not count as the bar height.
                    .onSizeChanged { if (barVisible && it.height > 0) barHeight = with(density) { it.height.toDp() } }
            )
        }
        AnimatedVisibility(
            visible = (pendingArea != null || searchingArea) && !panelOpen,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = headerBorder + 8.dp)
                // Read in layout: the animated gap does not recompose the screen.
                .offset { IntOffset(0, (pillMargin + barGap).roundToPx()) }
        ) {
            SearchAreaPill(
                // Without a pending area the pill can only be leaving: it goes compact, without unfolding the text
                // again while it fades.
                compact = searchingArea || pendingArea == null,
                loading = areaLoadVisible.value,
                onClick = {
                    val area = pendingArea
                    if (!searchingArea && area != null) {
                        haptics.selection()
                        searchingArea = true
                        areaLoad = true
                        onEvent(ExploreEvent.AreaSearched(area))
                        pendingArea = null
                        mapSelection = null
                        viewFullDetail = false
                    }
                }
            )
        }

        // 4. 3-anchor BottomSheet (Peek / 50% / 100%)
        BottomSheet3Anclajes(
            state = sheetState,
            totalHeight = totalHeight,
            peekHeight = peekHeight,
            topBarHeight = headerBorder + 8.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            // The destination is a snapshot of the state: the outgoing list keeps the selection it had. If it read
            // mapSelection live, when opening the detail from a row it would switch to "card selected" while leaving
            // and the morph would start from there, not from the tapped row.
            val sheetView: SheetView = mapSelection.let { id ->
                if (viewFullDetail && id != null) SheetView.Detail(id) else SheetView.StationList(id)
            }
            // Own layout: the morph overlay stays inside the sheet (under search field, FAB and scrim).
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                val transitionValue = this
                AnimatedContent(
                    targetState = sheetView,
                    // Choosing another pin or "View" inside the detail does not transform the container.
                    contentKey = { it is SheetView.Detail },
                    transitionSpec = {
                        fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                    }
                ) { view ->
                    val scope = remember(transitionValue, this) { SharedScope(transitionValue, this) }
                    CompositionLocalProvider(LocalSheetAnimatedScope provides scope) {
                        val selectedStation = (view as? SheetView.Detail)?.let { f ->
                            state.results.firstOrNull { it.station.id == f.id }?.station
                                ?: viewModel.stationById(f.id)
                        }
                        if (selectedStation != null && history != null && favorites != null) {
                            StationDetailContent(
                                station = selectedStation,
                                state = state,
                                history = history,
                                favorites = favorites,
                                onBack = { viewFullDetail = false },
                                onStationClick = { id ->
                                    mapSelection = id
                                    viewFullDetail = true
                                },
                                provinceAverage = viewModel::provinceAverage,
                                showBackAction = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            // Also if the detail cannot be painted (e.g. after process death, before the data
                            // arrives): better the list than a blank sheet.
                            StationsSheetContent(
                                state = state,
                                // Its own destination's, even if null: with "?: mapSelection" the outgoing list would
                                // read the selection live again.
                                selectedId = if (view is SheetView.StationList) view.selection else mapSelection,
                                currentMinute = currentMinute,
                                onViewDetail = ::openDetail,
                                onDirections = { lat, lon, name ->
                                    browser(lat, lon, name)
                                },
                                onUnmark = { mapSelection = null },
                                onSortOrderChange = {
                                    haptics.selection()
                                    onEvent(ExploreEvent.SortOrderSelected(it))
                                },
                                onStationClick = ::openDetail,
                                onViewAll = { onEvent(ExploreEvent.RadiusSelected(null)) },
                                onClearFilters = { onEvent(ExploreEvent.FiltersCleared) },
                                onRetry = { onEvent(ExploreEvent.ReloadRequested(force = true)) },
                                onCardHeight = { selectionCardHeight = it },
                                onSummaryHeight = { summaryHeight = maxOf(SUMMARY_HEIGHT, it) },
                                navInset = navInset
                            )
                        }
                    }
                }
            }
        }

        // 5. Scrim and floating controls: ABOVE the sheet and following its top edge.
        MenuScrim(visible = fabMenuExpanded, onClose = { closeMenu() })

        // Menu ceiling: the status bar (not the header, which with the menu open is under the scrim).
        val menuCeilingPx = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp).toPx() }
        val insetNavPx = with(density) { navInset.roundToPx() }
        // Last measured height of the controls block (does not go back to 0 when hidden); only read in layout, from
        // the snackbar.
        var controlsHeightPx by remember { mutableIntStateOf(0) }
        // Each action closes the menu before navigating.
        fun action(f: () -> Unit): () -> Unit = {
            closeMenu()
            f()
        }
        // Above HALF the controls hide (like the location button in Google Maps).
        val controlsVisible by remember {
            derivedStateOf {
                val a = sheetState.anchors
                a.size > 0 && !sheetState.offset.isNaN() &&
                    sheetState.offset >= a.positionOf(SheetAnchor.HALF) - 1f
            }
        }
        AnimatedVisibility(
            visible = controlsVisible || fabMenuExpanded,
            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Read in the layout phase: following the sheet does not recompose on every frame.
                .offset {
                    val y = sheetState.offset
                    if (y.isNaN()) IntOffset.Zero else IntOffset(0, (y - totalHeightPx).roundToInt())
                }
                // The internal scroll of the menu only activates if it exceeds maxHeight: it is limited to the gap
                // between the status bar and the sheet edge. At HALF the 5 items fit; on very short screens the menu
                // scrolls instead of moving the sheet.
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
                    visible = !fabMenuExpanded,
                    enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = motion.fastSpatialSpec()),
                    exit = fadeOut(motion.fastEffectsSpec())
                ) {
                    SmallFloatingActionButton(
                        onClick = ::recenter,
                        shape = MaterialTheme.shapes.medium,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        // Same margin the menu applies to the FAB, so they stay aligned.
                        modifier = Modifier.padding(end = 16.dp).floatingGlass(MaterialTheme.shapes.medium)
                    ) {
                        // Same button: the icon transforms into the indicator while the location is requested and
                        // goes back along the inverse path.
                        val expressive = remember { MotionScheme.expressive() }
                        AnimatedContent(
                            targetState = loadingLocation,
                            transitionSpec = { loadIconCrossfade(expressive) },
                            contentAlignment = Alignment.Center
                        ) { loading ->
                            if (loading) {
                                LoadingIndicator(
                                    Modifier
                                        .size(24.dp)
                                        .semantics { contentDescription = "Buscando tu ubicación" }
                                )
                            } else {
                                Icon(AppIcons.MyLocation, contentDescription = "Centrar en mi ubicación")
                            }
                        }
                    }
                }
                ExpressiveFabMenu(
                    expanded = fabMenuExpanded,
                    onExpandedChange = { open -> if (open) openMenu() else closeMenu() },
                    onGarage = action(onGarage),
                    onRouteMode = action(onRouteMode),
                    onFavorites = action(onFavorites),
                    onLpg = action { onTool(Tool.LPG) },
                    onSettings = action { onOpenSettings() }
                )
            }
        }

        // Follows the sheet edge above the controls; with them hidden (sheet above HALF) it drops to the foot of the
        // screen, over the list, instead of sticking to the header. Visibility is checked here because, hidden, the
        // AnimatedVisibility stops measuring and controlsHeightPx keeps the last height (does not go back to 0). Read
        // in layout: no recomposition.
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset {
                    val y = sheetState.offset
                    val visibleOnes = controlsVisible || fabMenuExpanded
                    if (y.isNaN() || !visibleOnes || controlsHeightPx == 0) IntOffset(0, -insetNavPx)
                    else IntOffset(0, (y - totalHeightPx).roundToInt() - controlsHeightPx)
                }
                .padding(bottom = 8.dp)
        )
    }

    if (showFilters) {
        FiltersSheet(
            filters = state.filters,
            availableBrands = state.availableBrands,
            locationAvailable = state.location is LocationState.Available,
            onRadiusChange = {
                haptics.selection()
                onEvent(ExploreEvent.RadiusSelected(it))
            },
            onMaxPriceChange = {
                if (it != state.filters.maxPrice) haptics.step()
                onEvent(ExploreEvent.MaxPriceChanged(it))
            },
            onOnly24hChange = {
                haptics.toggle(it)
                onEvent(ExploreEvent.Only24hChanged(it))
            },
            onBrandToggle = { brand ->
                haptics.toggle(brand !in state.filters.brands)
                onEvent(ExploreEvent.BrandToggled(brand))
            },
            onClear = { onEvent(ExploreEvent.FiltersCleared) },
            onClose = { showFilters = false }
        )
    }


    if (showProfileSelector && profiles != null) {
        ProfileSelectorSheet(
            profiles = profiles,
            onPick = { onEvent(ExploreEvent.ProfileActivated(it)) },
            onEdit = { onEditProfile(it) },
            onAdd = { onEditProfile(null) },
            onClose = { showProfileSelector = false }
        )
    }
}

/** What the sheet shows. The list carries the selection it was painted with. */
internal sealed interface SheetView {
    data class StationList(val selection: String?) : SheetView
    data class Detail(val id: String) : SheetView
}

// --------------------------------------------------------------- suggestions


