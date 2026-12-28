// The sheet (or, without a map, the single panel) that holds the list of stations or the detail of one.
package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.components.BottomSheet3Anclajes
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.SharedScope
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.features.explore.ui.components.StationsSheetContent

/** Room for the location button (40 dp), the tools button (56 dp), the gap between them and their margin. */
private val CONTROLS_CLEARANCE = 136.dp

/** Room for the tools FAB inside the expanded sheet so the last row is never covered. */
private val SHEET_FAB_CLEARANCE = 88.dp

/** The 3-anchor sheet (Peek / 50 % / 100 %): the list of stations or the detail of one. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BoxScope.ExploreSheet(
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
        anchors = layout.sheetAnchors,
        animationSpec = motion.defaultSpatialSpec(),
        modifier = Modifier.align(Alignment.BottomCenter)
    ) {
        ExploreSheetBody(state, screen, actions, layout, detail, bottomClearance = SHEET_FAB_CLEARANCE)
    }
}

/** What the sheet (or, without a map, the screen) shows: the list of stations or the detail of one. */
@Composable
internal fun ExploreSheetBody(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    detail: StationDetailSlot,
    /** Extra room under the list (the floating controls sit over its last rows when there is no sheet to follow). */
    bottomClearance: Dp = 0.dp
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
                    val closeDetail = { actions.closeSelection(BackStep.CLOSE_DETAIL) }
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
                        // The row marked in the list: with two panes, the station shown in the other pane.
                        markedId = selection.listSelectedId(actions.detailInSheet),
                        currentMinute = currentMinute,
                        onViewDetail = actions::openDetail,
                        onDirections = actions.openDirections,
                        onUnmark = { actions.closeSelection(BackStep.CLEAR_SELECTION) },
                        onSortOrderChange = {
                            actions.haptics.selection()
                            actions.onEvent(ExploreEvent.SortOrderSelected(it))
                        },
                        onStationClick = actions::openDetail,
                        onViewAll = { actions.onEvent(ExploreEvent.RadiusSelected(null)) },
                        onClearFilters = { actions.onEvent(ExploreEvent.FiltersCleared) },
                        onRetry = { actions.onEvent(ExploreEvent.ReloadRequested(force = true)) },
                        onNoLocationChip = { actions.onEvent(ExploreEvent.NoLocationChipClicked) },
                        onCardHeight = { screen.selectionCardHeight = it },
                        onSummaryHeight = { screen.summaryHeight = maxOf(SUMMARY_HEIGHT, it) },
                        navInset = layout.navInset + bottomClearance
                    )
                }
            }
        }
    }
}

/** Without a map (web, R5-D2): the list, or the detail on a phone, fills the screen under the header. */
@Composable
internal fun ExploreListPanel(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    detail: StationDetailSlot,
    top: () -> Dp = { listPanelTop(layout.headerBorder, indicatorGap = 0.dp, barGap = 0.dp) }
) {
    // The top is read in layout: the overlay animations do not recompose the list on every frame.
    Box(
        Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val topPx = top().roundToPx().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight - topPx)
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, topPx) }
            }
    ) {
        ExploreSheetBody(state, screen, actions, layout, detail, bottomClearance = CONTROLS_CLEARANCE)
    }
}
