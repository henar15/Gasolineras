package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.theme.components.SheetAnchor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The order in which the system "back" unwinds Explore. It was verified on a phone in R1 and must not change. */
class ExploreBackTest {

    private fun step(
        searchPanelOpen: Boolean = false,
        menuOpen: Boolean = false,
        detailShown: Boolean = false,
        sheet: SheetAnchor = SheetAnchor.PEEK,
        hasSelection: Boolean = false
    ) = backStep(searchPanelOpen, menuOpen, detailShown, sheet, hasSelection)

    @Test
    fun `given everything open when back is pressed then the search panel closes first`() {
        // GIVEN
        val sheet = SheetAnchor.EXPANDED

        // WHEN
        val result = step(searchPanelOpen = true, menuOpen = true, detailShown = true, sheet = sheet, hasSelection = true)

        // THEN
        assertEquals(BackStep.CLOSE_SEARCH_PANEL, result)
    }

    @Test
    fun `given the menu a detail and an expanded sheet when back is pressed then the menu closes first`() {
        assertEquals(BackStep.CLOSE_MENU, step(menuOpen = true, detailShown = true, sheet = SheetAnchor.EXPANDED))
    }

    @Test
    fun `given a detail an expanded sheet and a selection when back is pressed then the detail closes before the sheet`() {
        assertEquals(
            BackStep.CLOSE_DETAIL,
            step(detailShown = true, sheet = SheetAnchor.EXPANDED, hasSelection = true)
        )
    }

    @Test
    fun `given an expanded sheet and a selection when back is pressed then the sheet goes down to half`() {
        assertEquals(BackStep.SHEET_TO_HALF, step(sheet = SheetAnchor.EXPANDED, hasSelection = true))
    }

    @Test
    fun `given a half sheet and a selection when back is pressed then the sheet goes down to peek`() {
        assertEquals(BackStep.SHEET_TO_PEEK, step(sheet = SheetAnchor.HALF, hasSelection = true))
    }

    @Test
    fun `given a sheet at peek and a selection when back is pressed then the selection clears`() {
        assertEquals(BackStep.CLEAR_SELECTION, step(sheet = SheetAnchor.PEEK, hasSelection = true))
    }

    @Test
    fun `given a sheet at peek and nothing selected when back is pressed then Explore has nothing to close`() {
        assertEquals(BackStep.NONE, step())
    }

    @Test
    fun `given no sheet and nothing open when back is pressed then it leaves Explore although the sheet state says half`() {
        // GIVEN: without a map the sheet is never laid out and its state keeps its initial HALF
        val sheet = sheetForBack(sheetEnabled = false, current = SheetAnchor.HALF)

        // WHEN
        val result = step(sheet = sheet)

        // THEN
        assertEquals(BackStep.NONE, result)
    }

    @Test
    fun `given no sheet and a detail when back is pressed then the detail closes and nothing else`() {
        // GIVEN
        val sheet = sheetForBack(sheetEnabled = false, current = SheetAnchor.EXPANDED)

        // WHEN / THEN
        assertEquals(BackStep.CLOSE_DETAIL, step(detailShown = true, sheet = sheet))
        assertEquals(BackStep.NONE, step(sheet = sheet))
    }

    @Test
    fun `given a sheet when back reads its position then it is the real one`() {
        assertEquals(SheetAnchor.EXPANDED, sheetForBack(sheetEnabled = true, current = SheetAnchor.EXPANDED))
    }

    @Test
    fun `given the detail in the sheet when back closes it then the station stays marked`() {
        assertEquals(ExploreEvent.DetailClosed, backSelectionEvent(BackStep.CLOSE_DETAIL, detailInSheet = true, sheetEnabled = true))
    }

    @Test
    fun `given the detail in the right pane when back closes it then the selection is cleared`() {
        assertEquals(ExploreEvent.SelectionCleared, backSelectionEvent(BackStep.CLOSE_DETAIL, detailInSheet = false, sheetEnabled = true))
    }

    @Test
    fun `given the detail without a map when back closes it then the selection is cleared and the list returns`() {
        // GIVEN: no sheet to fold the detail into, so no card of the station can be shown either
        val detailInSheet = true

        // WHEN
        val event = backSelectionEvent(BackStep.CLOSE_DETAIL, detailInSheet, sheetEnabled = false)

        // THEN
        assertEquals(ExploreEvent.SelectionCleared, event)
    }

    @Test
    fun `given a marked station when back clears it then the selection is cleared in both layouts`() {
        assertEquals(ExploreEvent.SelectionCleared, backSelectionEvent(BackStep.CLEAR_SELECTION, detailInSheet = true, sheetEnabled = true))
        assertEquals(ExploreEvent.SelectionCleared, backSelectionEvent(BackStep.CLEAR_SELECTION, detailInSheet = false, sheetEnabled = true))
    }

    @Test
    fun `given a step that only moves a panel or the sheet when back is pressed then the selection is untouched`() {
        val others = listOf(
            BackStep.CLOSE_SEARCH_PANEL,
            BackStep.CLOSE_MENU,
            BackStep.SHEET_TO_HALF,
            BackStep.SHEET_TO_PEEK,
            BackStep.NONE
        )
        others.forEach { assertEquals(null, backSelectionEvent(it, detailInSheet = true, sheetEnabled = true), it.name) }
    }

    // ---------------------------------------------------------------- where the sheet goes after closing (A-24)

    private fun after(step: BackStep, detailInSheet: Boolean = true, sheetEnabled: Boolean = true) =
        sheetAnchorAfter(step, detailInSheet, sheetEnabled)

    @Test
    fun `given the detail in the sheet when it is closed then the sheet sinks to the height of the card left`() {
        assertEquals(SheetAnchor.PEEK, after(BackStep.CLOSE_DETAIL))
    }

    @Test
    fun `given the card of a station when it is closed then the sheet shows the list at half height`() {
        assertEquals(SheetAnchor.HALF, after(BackStep.CLEAR_SELECTION))
        assertEquals(SheetAnchor.HALF, after(BackStep.CLEAR_SELECTION, detailInSheet = false))
    }

    @Test
    fun `given the detail in the other pane when it is closed then the sheet stays where it is`() {
        assertEquals(null, after(BackStep.CLOSE_DETAIL, detailInSheet = false))
    }

    @Test
    fun `given no sheet when a selection is closed then nothing moves`() {
        assertEquals(null, after(BackStep.CLOSE_DETAIL, sheetEnabled = false))
        assertEquals(null, after(BackStep.CLEAR_SELECTION, sheetEnabled = false))
    }

    @Test
    fun `given a step that is not a closing when asking where the sheet goes then it adds no movement`() {
        val others = BackStep.entries - BackStep.CLOSE_DETAIL - BackStep.CLEAR_SELECTION
        others.forEach { assertEquals(null, after(it), it.name) }
    }
}
