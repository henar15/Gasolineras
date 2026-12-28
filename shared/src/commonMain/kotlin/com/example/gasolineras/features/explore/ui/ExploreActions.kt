package com.example.gasolineras.features.explore.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.platform.LocationService
import com.example.gasolineras.core.platform.rememberBrowser
import com.example.gasolineras.core.platform.rememberLocationService
import com.example.gasolineras.core.theme.components.Haptics
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.features.explore.domain.MIN_SUGGESTION_CHARS
import com.example.gasolineras.features.explore.ui.components.STARTUP_LOAD_WINDOW_MS
import com.example.gasolineras.features.explore.ui.components.rememberLoadVisible
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.explore_no_results_for
import com.example.gasolineras.resources.explore_update_failed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString

private const val SEARCH_RESULTS_WAIT_MS = 2_000L

/**
 * What the user can do on the Explore screen. It joins the screen state, the platform (haptics, location, browser, focus)
 * and the ViewModel events, so the pieces of the screen only say what happened.
 */
@OptIn(ExperimentalFoundationApi::class)
internal class ExploreActions(
    private val state: ExploreUiState,
    private val screen: ExploreScreenState,
    private val sheetState: AnchoredDraggableState<SheetAnchor>,
    /** How the sheet moves when the code (not the finger) moves it: the motion scheme's spatial spring. */
    private val sheetSpec: AnimationSpec<Float>,
    /** Set by the navigation layer: true opens the detail in the sheet (phone); false in the right pane (two panes). */
    val detailInSheet: Boolean,
    /** false without a map: there is no sheet to move. */
    val sheetEnabled: Boolean,
    val onEvent: (ExploreEvent) -> Unit,
    private val uiState: StateFlow<ExploreUiState>,
    val haptics: Haptics,
    val snackbar: SnackbarHostState,
    private val focusManager: FocusManager,
    private val scope: CoroutineScope,
    private val locationService: LocationService,
    val openDirections: (latitude: Double, longitude: Double, name: String) -> Unit
) {

    fun requestLocationAccess() {
        onEvent(ExploreEvent.LocationRequested)
        locationService.request { onEvent(ExploreEvent.LocationResultReceived(it)) }
    }

    /** A list row or a link: the station's detail opens, in the sheet or in the right pane as the layout decides. */
    fun openDetail(id: String) {
        onEvent(ExploreEvent.DetailOpened(id))
        if (detailInSheet && sheetEnabled) {
            // At HALF the map with the station and the detail are seen at once (also if it came from EXPANDED).
            scope.launch {
                if (sheetState.currentValue != SheetAnchor.HALF) sheetState.animateTo(SheetAnchor.HALF, sheetSpec)
            }
        }
    }

    /** A pin on the map: its card goes in the sheet at the lowest anchor. */
    fun selectPin(id: String) {
        onEvent(ExploreEvent.StationSelected(id))
        haptics.selection()
        if (sheetEnabled) scope.launch { sheetState.animateTo(SheetAnchor.PEEK, sheetSpec) }
    }

    fun recenter() {
        haptics.selection()
        screen.pendingArea = null
        if (state.area != null) onEvent(ExploreEvent.BackToMyLocation)
        if (state.location is LocationState.Available) screen.requestCamera() else requestLocationAccess()
    }

    /** The three suggestions close the keyboard and sound the same; each one then does its own thing. */
    fun pickSuggestion(action: () -> Unit) {
        haptics.selection()
        focusManager.clearFocus()
        action()
    }

    fun pickPlace(place: Place) = pickSuggestion {
        // Like "Search this area": the area changes and whatever was selected is no longer valid.
        screen.pendingArea = null
        onEvent(ExploreEvent.SelectionCleared)
        onEvent(ExploreEvent.PlaceSuggestionPicked(place))
        screen.requestCamera(point = place.point)
    }

    /** "Search this area": the pill asks for the area the camera is over. */
    fun searchPendingArea() {
        val area = screen.pendingArea
        if (screen.searchingArea || area == null) return
        haptics.selection()
        screen.searchingArea = true
        screen.areaLoad = true
        onEvent(ExploreEvent.AreaSearched(area))
        screen.pendingArea = null
        onEvent(ExploreEvent.SelectionCleared)
    }

    /**
     * Keyboard "Search": the text filter is already applied; here the results are also framed. It waits for the state
     * to reflect this text (debounce and reload of all Spain) so as not to frame or notify with the results of the
     * previous search.
     */
    fun searchWithKeyboard() {
        focusManager.clearFocus()
        val text = state.search.trim()
        if (text.isEmpty()) return
        scope.launch {
            val ready = withTimeoutOrNull(SEARCH_RESULTS_WAIT_MS) {
                uiState.first { it.filters.search.trim() == text && !it.loading }
            } ?: uiState.value
            if (ready.results.isNotEmpty()) {
                haptics.confirm()
                screen.requestCamera(framePoints = true)
            } else {
                haptics.error()
                snackbar.showSnackbar(getString(Res.string.explore_no_results_for, text))
            }
        }
    }

    fun clearFocus() = focusManager.clearFocus()

    /**
     * Closes the detail ([BackStep.CLOSE_DETAIL]) or the card ([BackStep.CLEAR_SELECTION]) and moves the sheet to
     * where that leaves it: the card's height, or the list at half height (A-24). Back, the detail's X and the card's
     * X all go through here.
     */
    fun closeSelection(step: BackStep) {
        backSelectionEvent(step, detailInSheet, sheetEnabled)?.let(onEvent)
        val anchor = sheetAnchorAfter(step, detailInSheet, sheetEnabled) ?: return
        scope.launch { sheetState.animateTo(anchor, sheetSpec) }
    }

    /** Stepped back handling Google Maps style: panel, menu, detail, then the sheet and the selection. */
    fun stepBack() {
        val step = nextBackStep
        closeSelection(step)
        when (step) {
            BackStep.CLOSE_SEARCH_PANEL -> focusManager.clearFocus()
            BackStep.CLOSE_MENU -> screen.fabMenuExpanded = false
            BackStep.SHEET_TO_HALF -> scope.launch { sheetState.animateTo(SheetAnchor.HALF, sheetSpec) }
            BackStep.SHEET_TO_PEEK -> scope.launch { sheetState.animateTo(SheetAnchor.PEEK, sheetSpec) }
            BackStep.CLOSE_DETAIL, BackStep.CLEAR_SELECTION, BackStep.NONE -> Unit
        }
    }

    /** What back would do now; [BackStep.NONE] lets the system handle it (leave Explore). */
    val nextBackStep: BackStep
        get() = backStep(
            searchPanelOpen = screen.panelOpen(state.search),
            menuOpen = screen.fabMenuExpanded,
            detailShown = state.selection.detailShown(detailInSheet),
            sheet = sheetForBack(sheetEnabled, sheetState.currentValue),
            hasSelection = state.selection.id != null
        )
}

/** Replaces the chips while typing; closes with empty text or without focus. */
internal fun ExploreScreenState.panelOpen(search: String): Boolean =
    focusedSearch && search.trim().length >= MIN_SUGGESTION_CHARS

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberExploreActions(
    state: ExploreUiState,
    screen: ExploreScreenState,
    sheetState: AnchoredDraggableState<SheetAnchor>,
    detailInSheet: Boolean,
    sheetEnabled: Boolean,
    onEvent: (ExploreEvent) -> Unit,
    stateFlow: StateFlow<ExploreUiState>
): ExploreActions {
    val sheetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val locationService = rememberLocationService()
    val openDirections = rememberBrowser()
    return remember(
        state, screen, sheetState, sheetSpec, detailInSheet, sheetEnabled,
        onEvent, stateFlow, haptics, snackbar, focusManager, scope, locationService, openDirections
    ) {
        ExploreActions(
            state = state,
            screen = screen,
            sheetState = sheetState,
            sheetSpec = sheetSpec,
            detailInSheet = detailInSheet,
            sheetEnabled = sheetEnabled,
            onEvent = onEvent,
            uiState = stateFlow,
            haptics = haptics,
            snackbar = snackbar,
            focusManager = focusManager,
            scope = scope,
            locationService = locationService,
            openDirections = openDirections
        )
    }
}

/** The effects that follow the state: resets, the first location, the notices and the "Search this area" cycle. */
@Composable
internal fun exploreEffects(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions
): State<Boolean> {
    val haptics = actions.haptics
    val currentMinute = rememberCurrentMinute()
    LaunchedEffect(currentMinute) { actions.onEvent(ExploreEvent.MinuteChanged(currentMinute)) }

    // Every profile really applied (change, new preferences or return after a while away) closes the detail,
    // selection, pending area and keyboard. It is compared with the last handled one (saveable, starts at the current
    // value): returning to Explore or rotating does not repeat it. After process death the ViewModel is a different
    // one and its counter does not match the saved one, so the restored detail is also closed.
    LaunchedEffect(state.resetCount) {
        if (state.resetCount != screen.resetHandled) {
            screen.resetHandled = state.resetCount
            screen.reset()
            actions.clearFocus()
        }
    }

    LaunchedEffect(Unit) {
        if (state.location is LocationState.Unknown) actions.requestLocationAccess()
    }

    val busy = state.updating || state.loading
    // Each load that starts is marked as the pill's or not; the mark is taken at start, so it does not depend on the
    // order in which the effects resume when finishing.
    LaunchedEffect(busy) {
        if (busy) screen.areaLoad = screen.searchingArea
    }

    val hasData = state.date.isNotEmpty()
    LaunchedEffect(state.error, hasData) {
        if (state.error != null && hasData) {
            if (!screen.areaLoad) haptics.error()
            actions.snackbar.showSnackbar(getString(Res.string.explore_update_failed))
            actions.onEvent(ExploreEvent.ErrorShown)
        }
    }

    var wasUpdating by remember { mutableStateOf(false) }
    LaunchedEffect(state.updating) {
        val finishedQuietly = wasUpdating && !state.updating && state.error == null
        if (finishedQuietly && !screen.areaLoad) haptics.confirm()
        wasUpdating = state.updating
    }

    GhostSelectionCleanup(state, actions)
    return areaSearchCycle(state, screen, haptics)
}

/**
 * Ends "Search this area": waits for the load it causes (if any) and the indicator, then gives the haptic of the result.
 * Returns whether the pill must show its indicator.
 */
@Composable
private fun areaSearchCycle(state: ExploreUiState, screen: ExploreScreenState, haptics: Haptics): State<Boolean> {
    val busy = state.updating || state.loading
    val areaLoadVisible = rememberLoadVisible(screen.searchingArea && busy)
    // Only decides the state (when the area search ends); the animation is driven by the specs.
    LaunchedEffect(screen.searchingArea) {
        if (!screen.searchingArea) return@LaunchedEffect
        val busyNow = snapshotFlow { state.updating || state.loading }
        // If the area falls inside what is already downloaded there is no reload: it is only re-filtered.
        val started = withTimeoutOrNull(STARTUP_LOAD_WINDOW_MS) { busyNow.first { it } } != null
        if (started) busyNow.first { !it }
        // Read when finished: the error notice clears it after showing the snackbar.
        val failure = started && state.error != null
        // The indicator, if it got to be seen, fulfills its minimum before the pill leaves.
        snapshotFlow { areaLoadVisible.value }.first { !it }
        if (failure || state.results.isEmpty()) haptics.error() else haptics.confirm()
        screen.searchingArea = false
    }
    return areaLoadVisible
}

/**
 * Ghost selection: the station is no longer in the results (e.g. another fuel) and there is no open detail. Without a
 * card or pin, back would spend a step with no effect. It waits until it is not loading so as not to clear it while the
 * data arrives after recreation.
 */
@Composable
private fun GhostSelectionCleanup(state: ExploreUiState, actions: ExploreActions) {
    val selection = state.selection
    val selectionInResults = remember(state.results, selection.id) {
        selection.id != null && state.results.any { it.station.id == selection.id }
    }
    LaunchedEffect(selectionInResults, selection, state.loading) {
        val ghost = selection.id != null && !selectionInResults
        if (ghost && !selection.detailOpen && !state.loading) actions.onEvent(ExploreEvent.SelectionCleared)
    }
}
