package com.example.gasolineras.features.explore.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pins how the screen state holds the selection today (R1b, before the selection moves to the ViewModel). The selection
 * lives here, per layout, which is what R1b fixes; these tests are replaced by the `StationSelection` ones.
 */
class ExploreScreenStateCharacterizationTest {

    private fun screen(saved: ExploreScreenState.Saved = ExploreScreenState.Saved()) = ExploreScreenState(saved)

    @Test
    fun `given a fresh screen when it is read then nothing is selected and no detail is open`() {
        // GIVEN
        val screen = screen()

        // THEN
        assertNull(screen.mapSelection)
        assertFalse(screen.viewFullDetail)
    }

    @Test
    fun `given a selected station when its detail is opened then the selection stays and the detail opens`() {
        // GIVEN
        val screen = screen()

        // WHEN
        screen.openDetailOf("a")

        // THEN
        assertEquals("a", screen.mapSelection)
        assertTrue(screen.viewFullDetail)
    }

    @Test
    fun `given an open detail when it is closed then the selection stays as a card`() {
        // GIVEN
        val screen = screen()
        screen.openDetailOf("a")

        // WHEN
        screen.closeDetail()

        // THEN
        assertEquals("a", screen.mapSelection)
        assertFalse(screen.viewFullDetail)
    }

    @Test
    fun `given an open detail and a pending area when the profile resets then everything closes`() {
        // GIVEN
        val screen = screen()
        screen.openDetailOf("a")
        screen.searchingArea = true

        // WHEN
        screen.reset()

        // THEN
        assertNull(screen.mapSelection)
        assertFalse(screen.viewFullDetail)
        assertFalse(screen.searchingArea)
    }

    @Test
    fun `given a saved selection when the screen is restored then the selection and the open detail come back`() {
        // GIVEN
        val saved = screen().also { it.openDetailOf("a") }.toSaved()

        // WHEN
        val restored = screen(saved)

        // THEN
        assertEquals("a", restored.mapSelection)
        assertTrue(restored.viewFullDetail)
    }
}
