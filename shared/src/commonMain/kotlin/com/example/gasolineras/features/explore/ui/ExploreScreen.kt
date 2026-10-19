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
import com.example.gasolineras.features.settings.ui.SettingsSheet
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

enum class Tool(val title: String) {
    ROUTE("Gasolineras en mi ruta"),
    LPG("¿Me conviene el GLP?"),
    REFUELS("Mis repostajes"),
    FAVORITES("Favoritas y alertas")
}

/** Sheet handle: 10 dp + 4 dp + 10 dp. */
private val HANDLE_HEIGHT = 24.dp
/** Minimum height of the summary header (summary + order buttons); it is measured and grows until it fits. */
private val SUMMARY_HEIGHT = 72.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel,
    settings: UserPreferences,
    history: HistoryRepository? = null,
    favorites: FavoritesRepository? = null,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    /** Only used in two-pane mode (detailInSheet = false): opens the detail in the right pane. */
    onStationClick: (String) -> Unit,
    /** true (mobile): the detail opens inside the sheet. false (two panes): it is delegated to [onStationClick]. */
    detailInSheet: Boolean = true,
    onOpenSettings: (() -> Unit)? = null,
    onTool: (Tool) -> Unit = {},
    onGarage: () -> Unit = { onTool(Tool.REFUELS) },
    onRouteMode: () -> Unit = { onTool(Tool.ROUTE) },
    onFavorites: () -> Unit = { onTool(Tool.FAVORITES) },
    onAdsPrivacy: (() -> Unit)? = null,
    profiles: Profiles? = null,
    onActivateProfile: (String) -> Unit = {},
    /** Saves the search into that profile and activates it. */
    onSaveToProfile: (id: String, search: SearchPreferences) -> Unit = { _, _ -> },
    /** Creates a profile with the active one's car and this search, and activates it. */
    onSaveAsNew: (name: String, type: VehicleType, search: SearchPreferences) -> Unit = { _, _, _ -> },
    /** null = new profile. */
    onEditProfile: (id: String?) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resets by viewModel.resets.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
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
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showProfileSelector by rememberSaveable { mutableStateOf(false) }
    val modifiedProfile = profiles != null && isModified(profiles.active, state.filters)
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
        viewModel.onLocationRequested()
        locationService.request(viewModel::onLocationResult)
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
        if (state.area != null) viewModel.onBackToMyLocation()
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
        viewModel.onPlaceSuggestion(place)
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
            viewModel.errorShown()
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
                                viewModel.onFuelChange(it)
                            }
                        )
                    }
                }

                // Opening the panel carries no haptic: the keyboard causes it.
                SearchWithPanel(
                    panelOpen = panelOpen,
                    search = search,
                    onSearchChange = viewModel::onSearchChange,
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
                    onBrand = { m -> pickSuggestion { viewModel.onBrandSuggestion(m) } },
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
                onRestore = { viewModel.applyProfile(profiles.active) },
                // markSaved goes before writing: the profile change caused by the save only updates the car and does
                // not clear the text or the area being explored.
                onRefresh = { id ->
                    val search = preferencesOf(state.filters)
                    viewModel.markSaved(id, search)
                    onSaveToProfile(id, search)
                },
                onSaveAsNew = { name, type ->
                    val search = preferencesOf(state.filters)
                    viewModel.markSaved(null, search)
                    onSaveAsNew(name, type, search)
                },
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
                        viewModel.onSearchArea(area)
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
                                    viewModel.onSortOrderChange(it)
                                },
                                onStationClick = ::openDetail,
                                onViewAll = { viewModel.onRadiusChange(null) },
                                onClearFilters = viewModel::clearFilters,
                                onRetry = { viewModel.load(force = true) },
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
                    onSettings = action { if (onOpenSettings != null) onOpenSettings() else showSettings = true }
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
                viewModel.onRadiusChange(it)
            },
            onMaxPriceChange = {
                if (it != state.filters.maxPrice) haptics.step()
                viewModel.onMaxPriceChange(it)
            },
            onOnly24hChange = {
                haptics.toggle(it)
                viewModel.onOnly24hChange(it)
            },
            onBrandToggle = { brand ->
                haptics.toggle(brand !in state.filters.brands)
                viewModel.onBrandToggle(brand)
            },
            onClear = viewModel::clearFilters,
            onClose = { showFilters = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onThemeModeChange = onThemeModeChange,
            onHighContrastChange = onHighContrastChange,
            onClose = { showSettings = false },
            onAdsPrivacy = onAdsPrivacy
        )
    }

    if (showProfileSelector && profiles != null) {
        ProfileSelectorSheet(
            profiles = profiles,
            onPick = onActivateProfile,
            onEdit = { onEditProfile(it) },
            onAdd = { onEditProfile(null) },
            onClose = { showProfileSelector = false }
        )
    }
}

/** What the sheet shows. The list carries the selection it was painted with. */
private sealed interface SheetView {
    data class StationList(val selection: String?) : SheetView
    data class Detail(val id: String) : SheetView
}

@Composable
private fun StationsSheetContent(
    state: ExploreUiState,
    selectedId: String?,
    currentMinute: LocalDateTime,
    onViewDetail: (String) -> Unit,
    onDirections: (Double, Double, String) -> Unit,
    onUnmark: () -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onStationClick: (String) -> Unit,
    onViewAll: () -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onCardHeight: (Dp) -> Unit,
    onSummaryHeight: (Dp) -> Unit,
    navInset: Dp
) {
    val selectedItem = state.results.firstOrNull { it.station.id == selectedId }
    val density = LocalDensity.current

    if (selectedItem != null) {
        // On leaving composition (deselection or station out of results) the peek goes back to the summary.
        DisposableEffect(Unit) { onDispose { onCardHeight(0.dp) } }
        // Selected Station mode in the Sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // It is measured so the peek grows to the card and its buttons.
                .onSizeChanged { onCardHeight(with(density) { it.height.toDp() }) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StationCard(
                item = selectedItem,
                level = priceLevel(selectedItem.price, state.cheapPrice, state.expensivePrice),
                currentMinute = currentMinute,
                tankLiters = state.filters.vehicle.tankLiters,
                onClick = { onViewDetail(selectedItem.station.id) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onViewDetail(selectedItem.station.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ver ficha")
                }

                val lat = selectedItem.station.latitude
                val lon = selectedItem.station.longitude
                if (lat != null && lon != null) {
                    FilledTonalButton(
                        onClick = { onDirections(lat, lon, selectedItem.station.brandLabel) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cómo llegar")
                    }
                }

                IconButton(onClick = onUnmark) {
                    Icon(Icons.Filled.Clear, contentDescription = "Cerrar selección")
                }
            }
        }
    } else {
        // List / General Summary mode
        Column(Modifier.fillMaxSize()) {
            // Sheet header on two lines: area summary and order (connected buttons). Only this header is measured
            // (not the list): with a large font the peek grows until it fits. Its height does not depend on the
            // sheet, so there is no measure → anchors → measure loop.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onSummaryHeight(with(density) { it.height.toDp() }) }
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val scope = when {
                    // With text the search covers all Spain and has no radius: it is neither "near" nor "in this
                    // area".
                    state.filters.search.isNotBlank() -> SummaryScope.SPAIN
                    state.area != null -> SummaryScope.AREA
                    state.location is LocationState.Available -> SummaryScope.NEAR
                    else -> SummaryScope.SPAIN
                }
                // The real minimum, not cheapPrice (25th percentile, only for coloring).
                val from = state.minPrice?.let { " · desde ${formatPrice(it)}" }.orEmpty()
                Text(
                    // During the first load there is no "0 stations": it is not yet known how many there are.
                    if (state.loading) "Buscando gasolineras…" else resultsSummary(state.results.size, scope) + from,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Without location only ordering by price makes sense: Best and Near need distance.
                val withLocation = state.location is LocationState.Available
                ConnectedButtons(
                    options = SortOrder.entries,
                    selected = state.filters.sortOrder,
                    label = { it.label },
                    onSelection = { if (it != state.filters.sortOrder) onSortOrderChange(it) },
                    enabled = { withLocation || it == SortOrder.PRICE },
                    disabledDescription = if (withLocation) null else "Activa la ubicación"
                )
            }

            when {
                state.loading -> InitialLoad(state.location, Modifier.padding(16.dp))
                state.error != null && state.date.isEmpty() -> Message(
                    title = "No se pudo descargar el listado",
                    text = state.error.asString(),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Button(onClick = onRetry) { Text("Reintentar") }
                }
                state.results.isEmpty() -> NoResults(
                    state = state,
                    onViewAll = onViewAll,
                    onClear = onClearFilters,
                    modifier = Modifier.padding(16.dp)
                )
                else -> PagedList(
                    results = state.results,
                    resetKey = state.filters to (state.location is LocationState.Available),
                    cheapPrice = state.cheapPrice,
                    expensivePrice = state.expensivePrice,
                    currentMinute = currentMinute,
                    tankLiters = state.filters.vehicle.tankLiters,
                    onStationClick = onStationClick,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp + navInset),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

// --------------------------------------------------------------- suggestions

/** Radius of the search container when it is already the suggestions panel. */
private val PANEL_RADIUS = 24.dp

/** Margin for the load to start after tapping the pill; if it does not start, there was nothing to download. */
private const val STARTUP_LOAD_WINDOW_MS = 300L
/** A shorter load shows no indicator. */
private const val INDICATOR_DELAY_MS = 300L
/** An indicator that gets to be seen stays at least this long, so it does not flicker. */
private const val MIN_INDICATOR_MS = 500L

/**
 * true only if [busy] lasts longer than [INDICATOR_DELAY_MS]; once visible it stays at least [MIN_INDICATOR_MS]. The
 * effect only decides the state (coroutine clock); the indicator animation is driven by the MotionScheme specs, so it
 * remains interruptible.
 */
@Composable
private fun rememberLoadVisible(busy: Boolean): State<Boolean> {
    val visible = remember { mutableStateOf(false) }
    var from by remember { mutableStateOf<TimeMark?>(null) }
    LaunchedEffect(busy) {
        if (busy) {
            if (!visible.value) {
                delay(INDICATOR_DELAY_MS)
                from = TimeSource.Monotonic.markNow()
                visible.value = true
            }
        } else if (visible.value) {
            val seen = from?.elapsedNow()?.inWholeMilliseconds ?: MIN_INDICATOR_MS
            if (seen < MIN_INDICATOR_MS) delay(MIN_INDICATOR_MS - seen)
            visible.value = false
        }
    }
    return visible
}

/** Icon ⇄ loading indicator in the same gap: crossfade with scale from 0.9 (never from 0). */
private fun <S> AnimatedContentTransitionScope<S>.loadIconCrossfade(expressive: MotionScheme): ContentTransform =
    (fadeIn(expressive.fastEffectsSpec()) + scaleIn(expressive.fastSpatialSpec(), initialScale = 0.9f)) togetherWith
        (fadeOut(expressive.fastEffectsSpec()) + scaleOut(expressive.fastSpatialSpec(), targetScale = 0.9f)) using
        SizeTransform(clip = false)

/** Swallows the touches of whatever is hidden underneath (chips faded under the panel). */
private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

/**
 * A single glass container: the search field on top and, with the panel open, the suggestions below. On opening it
 * goes from pill to card (radius interpolated in dp with an expressive spring), grows with animateContentSize and
 * turns opaque with effects; the content enters with a fade when the container has almost grown and, on closing,
 * leaves first.
 *
 * The text field always occupies the same place in the tree: moving it to another branch would take its focus away
 * and close the panel.
 */
@Composable
private fun SearchWithPanel(
    panelOpen: Boolean,
    search: String,
    onSearchChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFocus: (Boolean) -> Unit,
    activeFilters: Int,
    onFilters: () -> Unit,
    onRowHeight: (Int) -> Unit,
    onContainerHeight: (Int) -> Unit,
    profile: VehicleProfile?,
    modifiedProfile: Boolean,
    onProfile: () -> Unit,
    suggestions: Suggestions,
    onBrand: (String) -> Unit,
    onStation: (String) -> Unit,
    onPlace: (Place) -> Unit
) {
    val expressive = remember { MotionScheme.expressive() }
    val density = LocalDensity.current
    var rowHeight by remember { mutableStateOf(56.dp) }

    val progress by animateFloatAsState(
        if (panelOpen) 1f else 0f,
        expressive.defaultSpatialSpec()
    )
    // Pill (radius = height / 2) → card. In dp and not in %, so the bounce shows.
    val shape = RoundedCornerShape(lerp(rowHeight / 2, PANEL_RADIUS, progress).coerceAtLeast(0.dp))
    val opaque by animateFloatAsState(if (panelOpen) 1f else 0f, expressive.defaultEffectsSpec())
    val almostGrown by remember { derivedStateOf { progress > 0.7f } }
    val panelAlpha by animateFloatAsState(
        if (panelOpen && almostGrown) 1f else 0f,
        if (panelOpen) expressive.defaultEffectsSpec() else expressive.fastEffectsSpec()
    )
    // Stays composed while it fades; when removed, the container shrinks (inverse path).
    val composedPanel by remember(panelOpen) { derivedStateOf { panelOpen || panelAlpha > 0f } }

    // Glass over the map: the content inherits onSurface (Surface used to do it).
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { onContainerHeight(it.height) }
                // Before animateContentSize: the glass takes the animated size and its shadow is not clipped.
                .floatingGlass(shape, opaqueProgress = opaque)
                .animateContentSize(expressive.defaultSpatialSpec())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged {
                        rowHeight = with(density) { it.height.toDp() }
                        onRowHeight(it.height)
                    }
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                // 32 dp inside a row of 60: it does not change its height.
                if (profile != null) {
                    ProfileChip(profile = profile, modified = modifiedProfile, onClick = onProfile)
                    Spacer(Modifier.width(8.dp))
                }
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                TextField(
                    value = search,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            // With the profile chip next to it the whole phrase does not fit.
                            if (profile != null) "Buscar…" else "Buscar gasolinera o ciudad...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onFocus(it.isFocused) }
                )
                if (search.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                    }
                }
                BadgedBox(
                    badge = {
                        if (activeFilters > 0) Badge { Text("$activeFilters") }
                    }
                ) {
                    IconButton(onClick = onFilters) {
                        Icon(AppIcons.Tune, contentDescription = "Filtros")
                    }
                }
            }
            if (composedPanel) {
                SuggestionsPanel(
                    suggestions = suggestions,
                    // While it fades out on closing it can no longer be chosen again.
                    active = panelOpen,
                    onBrand = onBrand,
                    onStation = onStation,
                    onPlace = onPlace,
                    modifier = Modifier.graphicsLayer { alpha = panelAlpha }
                )
            }
        }
    }
}

/**
 * "Search this area" as an asynchronous button: when tapped the text fades and the pill compacts into a circle; if
 * the load drags on, the magnifier transforms into a LoadingIndicator.
 */
@Composable
private fun SearchAreaPill(compact: Boolean, loading: Boolean, onClick: () -> Unit) {
    val expressive = remember { MotionScheme.expressive() }
    // 40 dp tall: with 8 dp on each side of the 24 dp gap an exact circle remains.
    val start by animateDpAsState(if (compact) 8.dp else 12.dp, expressive.fastSpatialSpec())
    val end by animateDpAsState(if (compact) 8.dp else 16.dp, expressive.fastSpatialSpec())
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .floatingGlass(CircleShape, 3.dp)
                .clickable(enabled = !compact, role = Role.Button, onClick = onClick)
                .semantics { if (compact) contentDescription = "Buscando en esta zona" }
                .padding(start = start, end = end)
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = loading,
                    transitionSpec = { loadIconCrossfade(expressive) },
                    contentAlignment = Alignment.Center
                ) { c ->
                    if (c) {
                        LoadingIndicator(Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            AnimatedVisibility(
                visible = !compact,
                enter = fadeIn(expressive.defaultEffectsSpec()) +
                    expandHorizontally(expressive.fastSpatialSpec(), expandFrom = Alignment.Start),
                exit = fadeOut(expressive.fastEffectsSpec()) +
                    shrinkHorizontally(expressive.fastSpatialSpec(), shrinkTowards = Alignment.Start)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(6.dp))
                    Text("Buscar en esta zona", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

/** Search panel content: brands, places (Photon) and loaded stations. */
@Composable
private fun SuggestionsPanel(
    suggestions: Suggestions,
    active: Boolean,
    onBrand: (String) -> Unit,
    onStation: (String) -> Unit,
    onPlace: (Place) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 4.dp)
    ) {
        // Separates the field from the suggestions inside the same container.
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
        Spacer(Modifier.height(4.dp))
        val hasBrands = suggestions.brands.isNotEmpty()
        val hasStations = suggestions.stations.isNotEmpty()
        val hasPlaces = suggestions.places.isNotEmpty() || suggestions.searchingPlaces
        if (hasBrands) {
            suggestions.brands.forEach { brand ->
                PanelRow(active = active, onClick = { onBrand(brand) }, start = {
                    Icon(AppIcons.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text("Solo ${brand.titleFormat()}", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        // Places before stations: whoever types a city wants to go there, not to a street with that name.
        if (hasPlaces) {
            if (hasBrands) PanelSeparator()
            if (suggestions.searchingPlaces) {
                LinearWavyProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            suggestions.places.forEach { place ->
                PanelRow(active = active, onClick = { onPlace(place) }, start = {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }) {
                    Text(
                        place.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (place.detail.isNotBlank()) {
                        Text(
                            place.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (hasStations) {
            if (hasBrands || hasPlaces) PanelSeparator()
            suggestions.stations.forEach { item ->
                val g = item.station
                PanelRow(
                    active = active,
                    onClick = { onStation(g.id) },
                    start = { BrandLogo(g.brandLabel, size = 28.dp) },
                    end = {
                        Text(
                            formatPrice(item.price),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                ) {
                    Text(
                        g.brandLabel.titleFormat(),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        g.locality.titleFormat(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (suggestions.emptyState) {
            Text(
                "Sin sugerencias. Pulsa buscar para filtrar por este texto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun PanelSeparator() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), thickness = 0.5.dp)
}

@Composable
private fun PanelRow(
    active: Boolean,
    onClick: () -> Unit,
    start: @Composable () -> Unit,
    end: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = active, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { start() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { content() }
        if (end != null) {
            Spacer(Modifier.width(8.dp))
            end()
        }
    }
}

// ----------------------------------------------------------------- fuels

@Composable
internal fun FuelRow(
    selectedItem: FuelType,
    onChange: (FuelType) -> Unit,
    overMap: Boolean = true,
    margin: Dp = 0.dp
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = margin)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FuelType.entries.filter { it.primary }.forEach { fuel ->
            FuelChip(
                text = fuel.label,
                selectedItem = fuel == selectedItem,
                overMap = overMap,
                // Repeating the chosen one changes nothing: neither reload nor haptic.
                onClick = { if (fuel != selectedItem) onChange(fuel) }
            )
        }
        Box {
            // "More" opens a menu, it does not select: it is announced as a dropdown.
            FuelChip(
                text = if (selectedItem.primary) "Otros" else selectedItem.label,
                selectedItem = !selectedItem.primary,
                role = Role.DropdownList,
                overMap = overMap,
                onClick = { menuOpen = true }
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                FuelType.entries.filter { !it.primary }.forEach { fuel ->
                    DropdownMenuItem(
                        text = { Text(fuel.label) },
                        onClick = {
                            onChange(fuel)
                            menuOpen = false
                        }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------- states

@Composable
private fun InitialLoad(location: LocationState, modifier: Modifier = Modifier) {
    val (title, text) = when (location) {
        LocationState.Unknown, LocationState.Requesting ->
            "Buscando tu ubicación…" to "Así solo descargamos los precios de tu zona."
        is LocationState.Available ->
            "Descargando precios de tu zona…" to "Después se guardan en el móvil y la app abre al instante."
        else -> "Descargando precios de toda España…" to
            "Sin ubicación hay que bajar el listado completo (~12 MB); la primera vez tarda unos segundos."
    }
    Message(title = title, text = text, icon = null, modifier = modifier) {}
}

@Composable
private fun Message(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = AppIcons.Pump,
    actions: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            actions()
        }
    }
}

@Composable
private fun NoResults(
    state: ExploreUiState,
    onViewAll: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasFilters = state.activeFilters > 0 || state.filters.search.isNotBlank()
    Message(
        title = "No hay gasolineras con este criterio",
        text = if (hasFilters) "Prueba a ampliar el radio o quitar marcas o filtros." else "No se encontraron datos.",
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // With text the search already covers all Spain: the button would change nothing.
            if (state.filters.radiusKm != null && state.filters.search.isBlank()) {
                Button(onClick = onViewAll) { Text("Ver toda España") }
            }
            if (hasFilters) {
                Button(onClick = onClear) { Text("Limpiar filtros") }
            }
        }
    }
}

// --------------------------------------------------------------- card

@Composable
internal fun StationCard(
    item: StationItem,
    level: PriceLevel,
    currentMinute: LocalDateTime = LocalClock.current.localNow(),
    tankLiters: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = item.station
    val name = g.brandLabel.ifBlank { "Gasolinera" }
    val address = remember(g.id) { g.address.trim().trimEnd(',').trim().titleFormat() }
    val locality = remember(g.id) { g.locality.titleFormat() }

    val currentOpeningStatus = remember(g.id, g.schedule, currentMinute) {
        openingStatus(g.schedule, currentMinute)
    }
    // Long one for TalkBack; the short one is shown on screen.
    val spokenOpening = currentOpeningStatus?.let { openingText(it) } ?: if (g.opens24h) "Abierta · 24 h" else null
    val opening = currentOpeningStatus?.let { shortOpeningText(it) } ?: if (g.opens24h) "24 h" else null

    val cost = tankCost(item.price, tankLiters)
    // Against the nearest open one (the reference); null if it does not reach the threshold.
    val savings = item.savings
    val savingsText = when {
        item.isReference -> "Más cercana"
        savings == null -> null
        savings > 0 -> "Ahorras ${formatDecimal(savings, 2)} €"
        savings < 0 -> "+${formatDecimal(-savings, 2)} €"
        else -> null
    }

    val description = buildList {
        add(name)
        add(spokenPrice(item.price))
        level.spoken?.let(::add)
        item.distanceKm?.let { add("a ${spokenDistance(it)}") }
        if (locality.isNotBlank()) add(locality)
        spokenOpening?.let(::add)
        if (item.closed) add("cerrada ahora")
        when {
            item.isReference -> add("es la más cercana")
            savings == null -> Unit
            savings > 0 -> add("ahorras ${formatDecimal(savings, 2)} euros frente a la más cercana")
            savings < 0 -> add("${formatDecimal(-savings, 2)} euros más que la más cercana")
        }
        cost?.let { add("llenar el depósito, ${formatDecimal(it, 0)} euros") }
    }.joinToString(", ")

    val priceColors = LocalPriceColors.current
    val dotColor = if (item.closed) priceColors.expensive else when (currentOpeningStatus) {
        OpeningStatus.Open24h -> priceColors.cheap
        is OpeningStatus.Open -> {
            val nowMinute = currentMinute.hour * 60 + currentMinute.minute
            val diff = currentOpeningStatus.closesAtMinute - nowMinute
            val remainingMinutes = if (diff <= 0) diff + 24 * 60 else diff
            if (remainingMinutes in 1..60) {
                priceColors.notice
            } else {
                priceColors.cheap
            }
        }
        is OpeningStatus.Closed -> priceColors.expensive
        null -> if (g.opens24h) priceColors.cheap else null
    }

    // Inside the sheet, the scope of its AnimatedContent (card → detail header, with logo and price). Outside, the
    // navigation one: the whole card → DetailScreen.
    val sheetScope = LocalSheetAnimatedScope.current
    val scope = sheetScope ?: navigationScope()

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().sharedLimits("card-${g.id}", scope, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Closed: the content is dimmed, not the price pill (the price can still be read).
            val contentAlpha = if (item.closed) CLOSED_ALPHA else 1f
            BrandLogo(
                brandLabel = g.brandLabel,
                size = 36.dp,
                modifier = Modifier.alpha(contentAlpha).sharedItem("logo-${g.id}", sheetScope)
            )
            Column(Modifier.weight(1f).alpha(contentAlpha), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (locality.isNotBlank()) "$address · $locality" else address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Distance and opening inline; the colored dot carries the opening status.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.distanceKm?.let {
                        Text(formatDistance(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.distanceKm != null && opening != null) {
                        Text("·", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (opening != null) {
                        if (dotColor != null) Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                        Text(opening, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    // It goes last; if it does not fit the savings are clipped (with ellipsis), never the opening.
                    if (savingsText != null) {
                        if (item.distanceKm != null || opening != null) {
                            Text("·", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            savingsText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (savings != null && savings > 0 && !item.isReference) priceColors.cheap else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PricePill(
                    price = item.price,
                    level = level,
                    online = true,
                    modifier = Modifier.sharedLimits("precio-${g.id}", sheetScope, MaterialTheme.shapes.small)
                )
                if (cost != null) {
                    Text("Llenar ${formatEuros(cost)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Content alpha of a card that is closed right now. */
private const val CLOSED_ALPHA = 0.6f
