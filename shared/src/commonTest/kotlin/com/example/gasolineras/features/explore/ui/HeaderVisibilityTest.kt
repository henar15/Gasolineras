package com.example.gasolineras.features.explore.ui

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A-16: the search field and the fuel chips step aside while a station's detail fills the sheet or the panel. */
class HeaderVisibilityTest {
    @Test
    fun `given the list when deciding the header then it is shown`() {
        assertTrue(headerVisible(detailShown = false, searchPanelOpen = false))
    }

    @Test
    fun `given a detail open in the sheet when deciding the header then it steps aside`() {
        assertFalse(headerVisible(detailShown = true, searchPanelOpen = false))
    }

    @Test
    fun `given the search panel open over a detail when deciding the header then it stays`() {
        assertTrue(headerVisible(detailShown = true, searchPanelOpen = true))
    }
}
