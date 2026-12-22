package com.example.gasolineras.features.explore.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.priceLevel
import com.example.gasolineras.core.platform.HandleBack
import com.example.gasolineras.core.platform.MapPoint
import com.example.gasolineras.core.platform.StationsMap
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.computeSheetAnchors
import com.example.gasolineras.core.ui.components.ProfileSelectorSheet
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.explore.domain.PlacePrompt
import com.example.gasolineras.features.explore.domain.effectiveCenter
import com.example.gasolineras.features.explore.domain.isNewArea
import com.example.gasolineras.features.explore.ui.components.PlacePickerDialog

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
        val mapLower by remember(totalHeightPx, sheetAnchors, sheetState, density) {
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
