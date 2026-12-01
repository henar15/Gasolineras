package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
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
import com.example.gasolineras.core.platform.rememberReduceMotion
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.ExpressiveFabMenu
import com.example.gasolineras.core.theme.components.MenuScrim
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.computeSheetAnchors
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.core.ui.components.FuelRow
import com.example.gasolineras.core.ui.components.ProfileChangesBar
import com.example.gasolineras.core.ui.components.ProfileSelectorSheet
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.explore.domain.PlacePrompt
import com.example.gasolineras.features.explore.domain.effectiveCenter
import com.example.gasolineras.features.explore.domain.isNewArea
import com.example.gasolineras.features.explore.ui.components.PlacePickerDialog
import com.example.gasolineras.features.explore.ui.components.SearchAreaPill
import com.example.gasolineras.features.explore.ui.components.SearchWithPanel
import com.example.gasolineras.features.explore.ui.components.blockTouches
import com.example.gasolineras.features.explore.ui.components.loadIconCrossfade
import com.example.gasolineras.features.explore.ui.components.rememberLoadVisible
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.location_center
import com.example.gasolineras.resources.location_search_near_me
import com.example.gasolineras.resources.location_searching_description
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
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
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerBorder = statusTop + 8.dp + screen.headerHeight
    val selection = state.selection
    // A-16: with a detail filling the sheet (or the panel without a map) the header steps aside and gives it its room.
    val headerShown = headerVisible(selection.sheetDetailId(actions.detailInSheet) != null, panelOpen)
    val contentTop = if (headerShown) headerBorder else statusTop
    val selectedId = selection.id
    val selectionInResults = remember(state.results, selectedId) {
        selectedId != null && state.results.any { it.station.id == selectedId }
    }
    val showingCard = selectionInResults && !state.selection.detailOpen
    // With a selected station the peek grows to its card (like Google Maps): nothing is cut off.
    val peekHeight = HANDLE_HEIGHT + navInset +
        if (showingCard && screen.selectionCardHeight > 0.dp) screen.selectionCardHeight else screen.summaryHeight

    HandleBack(active = actions.nextBackStep != BackStep.NONE) { actions.stepBack() }

    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val totalHeightPx = with(density) { maxHeight.toPx() }
        // The sheet's anchors, here and not inside the sheet: the map gap below uses these same ones in this same
        // composition, never the ones the sheet still holds from the previous height (R1c, option B).
        val sheetAnchors = remember(totalHeightPx, peekHeight, contentTop) {
            with(density) {
                computeSheetAnchors(totalHeightPx, peekHeight.toPx(), (contentTop + SHEET_TOP_GAP).toPx())
            }
        }
        // Gap covered by the sheet at the anchor it is heading to (changes per anchor, not per frame).
        val mapLower by remember(totalHeightPx, sheetAnchors) {
            derivedStateOf {
                val position = sheetAnchors.positionOf(mapGapAnchor(sheetState.targetValue))
                with(density) { coveredHeightPx(totalHeightPx, position).toDp() }
            }
        }
        val layout = ExploreLayout(maxHeight, totalHeightPx, navInset, headerBorder, peekHeight, sheetAnchors, mapLower)

        if (showMap) ExploreMapLayer(state, screen, actions, layout)
        ExploreHeader(state, screen, actions, panelOpen, shown = headerShown)
        val gaps = rememberOverlayGaps(state, screen, panelOpen)
        ExploreOverlays(state, screen, actions, layout, panelOpen, areaLoadVisible, gaps)
        if (showMap) {
            ExploreSheet(state, screen, sheetState, actions, layout, detail)
        } else {
            ExploreListPanel(
                state, screen, actions, layout, detail,
                top = {
                    if (headerShown) listPanelTop(layout.headerBorder, gaps.pillMargin, gaps.barGap) else statusTop
                }
            )
        }
        ExploreControls(
            screen, sheetState, actions, navigation, layout,
            requestingLocation = state.location is LocationState.Requesting,
            followSheet = showMap,
            // Without a map the detail fills the panel: the location button would float over its content.
            showRecenter = recenterShown(
                showMap, state.location, state.area,
                detailFillsPanel = selection.sheetDetailId(actions.detailInSheet) != null
            ),
            showTools = toolsMenuShown(selection, actions.detailInSheet)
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

/**
 * The floating controls on top: the search field (which becomes the suggestions panel) and the fuel selector. While a
 * detail fills the sheet it is not [shown] (A-16): it slides up and fades; with "reduce motion" it only fades.
 */
@Composable
private fun BoxScope.ExploreHeader(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    panelOpen: Boolean,
    shown: Boolean
) {
    val density = LocalDensity.current
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter).then(headerStepAside(shown))
            // Open or closing, above the sheet; otherwise the menu scrim must cover it.
            .zIndex(if (panelOpen || screen.grownContainer) 1f else 0f)
            .statusBarsPadding()
            .padding(horizontal = Spacing.screen, vertical = Spacing.item)
    ) {
        Box {
            // Closed-state layer: gap for the search field and chips. Only the search row and the chips are measured,
            // which do not change when the panel opens: the container grows above without moving the map or the sheet
            // anchors.
            Column {
                Spacer(Modifier.height(screen.searchHeight + 8.dp))
                val chipsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                val chipsAlpha by animateFloatAsState(if (panelOpen) 0f else 1f, chipsSpec)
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
                onEscape = actions::clearFocus,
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
            LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(top = Spacing.tight))
        }
    }
}

/**
 * The space the overlays under the header take: the update indicator pushes them down ([pillMargin]) and the
 * "Unsaved changes" bar pushes the pill down ([barGap]). The animated values are read lazily (in layout), so a frame
 * of the animation does not recompose the screen.
 */
@Stable
internal class OverlayGaps(
    private val pillMarginState: State<Dp>,
    private val barGapState: State<Dp>,
    val barVisible: Boolean,
    private val barHeightState: MutableState<Dp>
) {
    val pillMargin: Dp get() = pillMarginState.value
    val barGap: Dp get() = barGapState.value
    var barHeight: Dp
        get() = barHeightState.value
        set(value) {
            barHeightState.value = value
        }
}

@Composable
private fun rememberOverlayGaps(state: ExploreUiState, screen: ExploreScreenState, panelOpen: Boolean): OverlayGaps {
    val motion = MaterialTheme.motionScheme
    val pillMargin = animateDpAsState(
        if (state.updating && !screen.searchingArea && !panelOpen) 8.dp else 0.dp,
        motion.fastSpatialSpec()
    )
    val barVisible = state.profiles != null && state.profileModified && !panelOpen
    val barHeight = remember { mutableStateOf(48.dp) }
    val barGap = animateDpAsState(if (barVisible) barHeight.value + 8.dp else 0.dp, motion.fastSpatialSpec())
    return OverlayGaps(pillMargin, barGap, barVisible, barHeight)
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
    areaLoadVisible: Boolean,
    gaps: OverlayGaps
) {
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val profiles = state.profiles
    if (profiles != null) {
        ProfileChangesBar(
            visible = gaps.barVisible,
            active = profiles.active,
            others = profiles.items.filter { it.id != profiles.activeId },
            // The active profile does not change: it is enough to apply it again (without writing to disk).
            onRestore = { actions.onEvent(ExploreEvent.ProfileRestored) },
            onRefresh = { id -> actions.onEvent(ExploreEvent.SavedToProfile(id)) },
            onSaveAsNew = { name, type -> actions.onEvent(ExploreEvent.SavedAsNewProfile(name, type)) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = layout.headerBorder + 8.dp)
                .offset { IntOffset(0, gaps.pillMargin.roundToPx()) }
                // Hidden it only measures the accessibility notice (1 dp): it does not count as the bar height.
                .onSizeChanged {
                    if (gaps.barVisible && it.height > 0) gaps.barHeight = with(density) { it.height.toDp() }
                }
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
            .offset { IntOffset(0, (gaps.pillMargin + gaps.barGap).roundToPx()) }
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
    followSheet: Boolean,
    showRecenter: Boolean,
    showTools: Boolean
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
        ControlsColumn(
            screen = screen,
            actions = actions,
            navigation = navigation,
            requestingLocation = requestingLocation,
            followSheet = followSheet,
            showRecenter = showRecenter,
            showTools = showTools
        )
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
            .padding(bottom = Spacing.item)
            .aboveNotices()
    )
}

/** Location button and tools menu stacked above the sheet edge. */
@Composable
private fun ControlsColumn(
    screen: ExploreScreenState,
    actions: ExploreActions,
    navigation: ExploreNavigation,
    requestingLocation: Boolean,
    followSheet: Boolean,
    showRecenter: Boolean,
    showTools: Boolean
) {
    val motion = MaterialTheme.motionScheme
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        AnimatedVisibility(
            visible = !screen.fabMenuExpanded && showRecenter,
            enter = motion.popIn(),
            exit = fadeOut(motion.fastEffectsSpec())
        ) {
            RecenterButton(loading = requestingLocation, withMap = followSheet, onClick = actions::recenter)
        }
        // With the detail in the sheet or the single panel the FAB would cover its action bar (A-01). It leaves with
        // scale and alpha; the menu, if open, keeps it (the detail cannot open under the scrim).
        AnimatedVisibility(
            visible = showTools || screen.fabMenuExpanded,
            enter = motion.popIn(),
            exit = fadeOut(motion.fastEffectsSpec()) +
                scaleOut(targetScale = 0.92f, animationSpec = motion.fastSpatialSpec())
        ) {
            ToolsMenu(screen, navigation)
        }
    }
}

/** The location button: the icon becomes the indicator while the position is requested. */
@Composable
private fun RecenterButton(loading: Boolean, withMap: Boolean, onClick: () -> Unit) {
    val loadingLocation by rememberLoadVisible(loading)
    SmallFloatingActionButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        // Same margin the menu applies to the FAB, so they stay aligned.
        modifier = Modifier.padding(end = Spacing.screen).floatingGlass(MaterialTheme.shapes.medium)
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
                // Without a map it does not center anything: it goes back to searching near the user.
                val description = if (withMap) Res.string.location_center else Res.string.location_search_near_me
                Icon(AppIcons.MyLocation, contentDescription = stringResource(description))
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
            positionKnown = state.hasSearchPosition,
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
    val picker = state.placePicker
    if (picker.prompt == PlacePrompt.DIALOG) {
        PlacePickerDialog(
            query = picker.query,
            places = picker.places,
            searching = picker.searching,
            radiusKm = state.filters.radiusKm,
            onQueryChange = { actions.onEvent(ExploreEvent.PlaceQueryChanged(it)) },
            onPick = actions::pickPlace,
            onRadiusChange = {
                haptics.selection()
                actions.onEvent(ExploreEvent.RadiusSelected(it))
            },
            onDismiss = { actions.onEvent(ExploreEvent.PlacePickerDismissed) }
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
