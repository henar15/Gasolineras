package com.example.gasolineras.features.stationdetail.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class PriceChartTest {

    @Test
    fun `given zero width when computing touched index then it returns zero`() {
        assertEquals(0, indexIn(x = 10f, width = 0f, left = 36f, n = 5))
    }

    @Test
    fun `given width not wider than left axis when computing touched index then it returns zero`() {
        assertEquals(0, indexIn(x = 36f, width = 36f, left = 36f, n = 5))
    }

    @Test
    fun `given single point when computing touched index then it returns zero`() {
        assertEquals(0, indexIn(x = 100f, width = 200f, left = 36f, n = 1))
    }

    @Test
    fun `given touch before left axis or past right edge when computing index then it clamps`() {
        assertEquals(0, indexIn(x = -20f, width = 200f, left = 40f, n = 5))
        assertEquals(4, indexIn(x = 250f, width = 200f, left = 40f, n = 5))
    }

    @Test
    fun `given touch at midpoint when computing index then it returns middle point`() {
        assertEquals(2, indexIn(x = 120f, width = 200f, left = 40f, n = 5))
    }
}
