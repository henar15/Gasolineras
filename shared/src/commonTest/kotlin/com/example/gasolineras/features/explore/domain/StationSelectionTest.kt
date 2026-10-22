package com.example.gasolineras.features.explore.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The one station the user has chosen, whichever layout paints it. */
class StationSelectionTest {

    @Test
    fun `given nothing selected when a pin is selected then the station is marked without a detail`() {
        // GIVEN
        val selection = StationSelection()

        // WHEN
        val result = selection.selected("a")

        // THEN
        assertEquals(StationSelection(id = "a", detailOpen = false), result)
    }

    @Test
    fun `given a marked station when its detail is opened then the same station has its detail open`() {
        // GIVEN
        val selection = StationSelection().selected("a")

        // WHEN
        val result = selection.detailOpened("a")

        // THEN
        assertEquals(StationSelection(id = "a", detailOpen = true), result)
    }

    @Test
    fun `given nothing selected when a detail is opened then it is also the selected station`() {
        // WHEN
        val result = StationSelection().detailOpened("b")

        // THEN
        assertEquals(StationSelection(id = "b", detailOpen = true), result)
    }

    @Test
    fun `given an open detail when another pin is selected then the detail closes and the new station is marked`() {
        // GIVEN
        val selection = StationSelection().detailOpened("a")

        // WHEN
        val result = selection.selected("b")

        // THEN
        assertEquals(StationSelection(id = "b", detailOpen = false), result)
    }

    @Test
    fun `given an open detail when another detail is opened then the selection moves to it`() {
        // GIVEN
        val selection = StationSelection().detailOpened("a")

        // WHEN
        val result = selection.detailOpened("b")

        // THEN
        assertEquals(StationSelection(id = "b", detailOpen = true), result)
    }

    @Test
    fun `given an open detail when it is closed then the station stays marked`() {
        // GIVEN
        val selection = StationSelection().detailOpened("a")

        // WHEN
        val result = selection.detailClosed()

        // THEN
        assertEquals(StationSelection(id = "a", detailOpen = false), result)
    }

    @Test
    fun `given nothing selected when a detail is closed then nothing is selected`() {
        // WHEN
        val result = StationSelection().detailClosed()

        // THEN
        assertEquals(StationSelection(), result)
    }

    @Test
    fun `given an open detail when the selection is cleared then nothing is selected and no detail is open`() {
        // GIVEN
        val selection = StationSelection().detailOpened("a")

        // WHEN
        val result = selection.cleared()

        // THEN
        assertEquals(StationSelection(), result)
    }
}
