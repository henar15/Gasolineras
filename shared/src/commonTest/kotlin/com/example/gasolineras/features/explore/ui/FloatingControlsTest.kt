package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.features.explore.domain.StationSelection
import kotlin.test.Test
import kotlin.test.assertEquals

class FloatingControlsTest {

    @Test
    fun `given nothing selected when deciding the tools button then it is shown`() {
        // GIVEN
        val selection = StationSelection()

        // WHEN
        val shown = toolsMenuShown(selection, detailInSheet = true)

        // THEN
        assertEquals(true, shown)
    }

    @Test
    fun `given a pin card in the sheet when deciding the tools button then it is shown`() {
        // GIVEN
        val selection = StationSelection().selected("a")

        // WHEN
        val shown = toolsMenuShown(selection, detailInSheet = true)

        // THEN
        assertEquals(true, shown)
    }

    @Test
    fun `given the detail open in the sheet or the single panel when deciding the tools button then it is hidden`() {
        // GIVEN
        val selection = StationSelection().detailOpened("a")

        // WHEN
        val shown = toolsMenuShown(selection, detailInSheet = true)

        // THEN
        assertEquals(false, shown)
    }

    @Test
    fun `given the detail open in the right pane when deciding the tools button then it stays over the list`() {
        // GIVEN
        val selection = StationSelection().detailOpened("a")

        // WHEN
        val shown = toolsMenuShown(selection, detailInSheet = false)

        // THEN
        assertEquals(true, shown)
    }
}
