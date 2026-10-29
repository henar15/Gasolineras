package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.features.explore.domain.StationSelection

/*
 * How each layout paints the one selection. The navigation layer decides the layout and passes [detailInSheet]
 * (true: the detail opens in the sheet; false: two panes, the detail goes in the right pane); these functions only
 * project the selection, they hold no state.
 */

/** The station whose detail is in the sheet: only on a phone, and only when its detail is open. */
internal fun StationSelection.sheetDetailId(detailInSheet: Boolean): String? =
    if (detailInSheet && detailOpen) id else null

/** The station whose detail is in the right pane: with two panes, the selected one, marked by a pin or opened from a row. */
internal fun StationSelection.paneDetailId(detailInSheet: Boolean): String? = if (detailInSheet) null else id

/** The row of the list that is marked: the station whose detail is in the other pane, so only with two panes. */
internal fun StationSelection.listSelectedId(detailInSheet: Boolean): String? = paneDetailId(detailInSheet)

/** The station whose card the sheet shows: the marked one, as long as its detail is not what the user asked for. */
internal fun StationSelection.cardId(): String? = if (detailOpen) null else id

/** Whether a detail is on screen, in the sheet or in the pane: it is what the first step of "back" closes. */
internal fun StationSelection.detailShown(detailInSheet: Boolean): Boolean =
    sheetDetailId(detailInSheet) != null || paneDetailId(detailInSheet) != null

/**
 * What closes the detail on screen. In the sheet it folds back into the station's card; in the right pane, or without
 * a sheet (no map), there is no card to fold into, so the selection is cleared and the screen goes back to the list
 * (or the pane to its empty state).
 */
internal fun closeDetailEvent(detailInSheet: Boolean, sheetEnabled: Boolean): ExploreEvent.Selection =
    if (detailInSheet && sheetEnabled) ExploreEvent.DetailClosed else ExploreEvent.SelectionCleared
