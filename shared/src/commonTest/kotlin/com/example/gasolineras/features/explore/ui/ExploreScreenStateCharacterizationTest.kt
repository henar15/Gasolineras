package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.utils.GeoCoordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the screen state still holds after the selection moved to the ViewModel (R1b). The selection transitions these
 * tests pinned before the change (`openDetailOf`, `closeDetail`, `reset` clearing the selection) are now
 * `StationSelectionTest` and `ExploreViewModelSelectionTest`.
 */
class ExploreScreenStateCharacterizationTest {

    private fun screen(saved: ExploreScreenState.Saved = ExploreScreenState.Saved()) = ExploreScreenState(saved)

    @Test
    fun `given a pending area and an area search when the profile resets then both close`() {
        // GIVEN
        val screen = screen()
        screen.pendingArea = GeoCoordinate(40.0, -3.0)
        screen.searchingArea = true

        // WHEN
        screen.reset()

        // THEN
        assertNull(screen.pendingArea)
        assertFalse(screen.searchingArea)
    }

    @Test
    fun `given open panels when the screen is restored then the panels and the handled reset come back`() {
        // GIVEN
        val saved = ExploreScreenState.Saved(
            showFilters = true,
            showProfileSelector = true,
            initialFramingDone = true,
            resetHandled = 3
        )

        // WHEN
        val restored = screen(saved).toSaved()

        // THEN
        assertEquals(saved, restored)
        assertTrue(restored.showFilters)
    }
}
