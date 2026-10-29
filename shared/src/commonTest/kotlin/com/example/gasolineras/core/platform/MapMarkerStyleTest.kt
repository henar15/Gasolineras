package com.example.gasolineras.core.platform

import com.example.gasolineras.core.domain.PriceLevel
import kotlin.test.Test
import kotlin.test.assertTrue

/** A-27: far out, a map dot tells its price level by size and halo too, not only by color. */
class MapMarkerStyleTest {
    private val cheap = markerStyleFor(PriceLevel.CHEAP)
    private val normal = markerStyleFor(PriceLevel.NORMAL)
    private val expensive = markerStyleFor(PriceLevel.EXPENSIVE)

    @Test
    fun `given the three levels when styling their dots then the cheaper the bigger`() {
        assertTrue(cheap.radiusDp > normal.radiusDp, "$cheap vs $normal")
        assertTrue(normal.radiusDp > expensive.radiusDp, "$normal vs $expensive")
    }

    @Test
    fun `given an expensive dot when styling it then its halo is thicker than a normal one`() {
        assertTrue(expensive.haloDp > normal.haloDp, "$expensive vs $normal")
    }

    @Test
    fun `given any level when styling its dot then the whole dot stays a small target`() {
        // The outer edge (dot + halo) of every level within 7 and 11 dp: none disappears and none hides the map.
        listOf(cheap, normal, expensive).forEach { style ->
            assertTrue(style.radiusDp + style.haloDp in 7f..11f, "$style")
        }
    }
}
