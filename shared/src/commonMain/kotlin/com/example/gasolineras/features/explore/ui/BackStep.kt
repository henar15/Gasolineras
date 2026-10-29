package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.theme.components.SheetAnchor

/** What the system "back" does next on the Explore screen. */
internal enum class BackStep {
    CLOSE_SEARCH_PANEL,
    CLOSE_MENU,
    CLOSE_DETAIL,
    SHEET_TO_HALF,
    SHEET_TO_PEEK,
    CLEAR_SELECTION,

    /** Nothing left to close: back leaves Explore. */
    NONE
}

/** The selection event a back [step] sends, if it changes the selection (the other steps move panels or the sheet). */
internal fun backSelectionEvent(
    step: BackStep,
    detailInSheet: Boolean,
    sheetEnabled: Boolean
): ExploreEvent.Selection? = when (step) {
    BackStep.CLOSE_DETAIL -> closeDetailEvent(detailInSheet, sheetEnabled)
    BackStep.CLEAR_SELECTION -> ExploreEvent.SelectionCleared
    else -> null
}

/** The sheet position back must consider. Without a sheet (no map: the list fills the screen) it never moves it. */
internal fun sheetForBack(sheetEnabled: Boolean, current: SheetAnchor): SheetAnchor =
    if (sheetEnabled) current else SheetAnchor.PEEK

/**
 * Back is handled Google Maps style, one step at a time: the search panel, the tools menu, the detail, the sheet (down to
 * HALF, then to PEEK) and finally the selected station. The first step that applies wins.
 *
 * @param detailShown whether a station detail is on screen (in the sheet or in the right pane).
 * @param hasSelection whether a station is selected (pin or card).
 */
internal fun backStep(
    searchPanelOpen: Boolean,
    menuOpen: Boolean,
    detailShown: Boolean,
    sheet: SheetAnchor,
    hasSelection: Boolean
): BackStep = when {
    searchPanelOpen -> BackStep.CLOSE_SEARCH_PANEL
    menuOpen -> BackStep.CLOSE_MENU
    detailShown -> BackStep.CLOSE_DETAIL
    sheet == SheetAnchor.EXPANDED -> BackStep.SHEET_TO_HALF
    sheet == SheetAnchor.HALF -> BackStep.SHEET_TO_PEEK
    hasSelection -> BackStep.CLEAR_SELECTION
    else -> BackStep.NONE
}

/**
 * Where the sheet goes after a closing [step] (A-24), or null if it stays. Closing the detail in the sheet leaves the
 * station's card: the sheet sinks to its height (PEEK measures the card) instead of leaving half a sheet empty under
 * it. Closing the card goes back to the list at half height. Without a sheet, or with the detail in the other pane,
 * nothing moves.
 */
internal fun sheetAnchorAfter(step: BackStep, detailInSheet: Boolean, sheetEnabled: Boolean): SheetAnchor? = when {
    !sheetEnabled -> null
    step == BackStep.CLOSE_DETAIL && detailInSheet -> SheetAnchor.PEEK
    step == BackStep.CLEAR_SELECTION -> SheetAnchor.HALF
    else -> null
}
