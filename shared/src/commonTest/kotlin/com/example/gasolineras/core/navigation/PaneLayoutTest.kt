package com.example.gasolineras.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A-03: two panes from 720 dp (600 in landscape); the list takes 42 % of the width, between 300 and 420 dp. */
class PaneLayoutTest {
    @Test
    fun `given a portrait window when deciding the panes then two start at 720 dp`() {
        assertFalse(twoPanes(widthDp = 719f, heightDp = 1000f))
        assertTrue(twoPanes(widthDp = 720f, heightDp = 1000f))
    }

    @Test
    fun `given a landscape window when deciding the panes then two start at 600 dp`() {
        assertTrue(twoPanes(widthDp = 600f, heightDp = 400f))
        assertFalse(twoPanes(widthDp = 599f, heightDp = 400f))
    }

    @Test
    fun `given a narrow portrait window when deciding the panes then there is one`() {
        assertFalse(twoPanes(widthDp = 600f, heightDp = 900f))
    }

    @Test
    fun `given a window width when sizing the list then it is 42 percent within 300 and 420 dp`() {
        assertEquals(302.4f, listPaneWidth(720f), 0.01f)
        assertEquals(344.4f, listPaneWidth(820f), 0.01f)
        assertEquals(420f, listPaneWidth(1440f))
        assertEquals(300f, listPaneWidth(500f))
    }

    @Test
    fun `given a narrow two pane window when sizing the panes then both still fit`() {
        // GIVEN 600 dp in landscape: two panes, but two lists of 300 dp and the 16 dp gap would need 616
        val width = 600f

        // WHEN
        val pane = panePreferredWidth(width, spacerDp = 16f)

        // THEN
        assertEquals(292f, pane)
        assertEquals(420f, panePreferredWidth(1440f, spacerDp = 16f))
    }
}
