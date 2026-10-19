package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FillUpTest {
    @Test
    fun `given a tank when computing its cost then price is multiplied by liters`() {
        assertEquals(82.95, tankCost(price = 1.659, liters = 50)!!, 0.001)
    }

    @Test
    fun `given no tank when computing cost then there is none`() {
        assertNull(tankCost(price = 1.659, liters = 0))
    }

    @Test
    fun `given savings under three cents when showing then they are hidden`() {
        assertNull(visibleSavings(price = 1.70, average = 1.72, samples = 10))      // 0,02
        assertEquals(0.08, visibleSavings(price = 1.70, average = 1.78, samples = 10)!!, 1e-9)
        assertNull(visibleSavings(price = 1.70, average = 1.78, samples = 2))       // unreliable average
        assertNull(visibleSavings(price = 1.80, average = 1.78, samples = 10))      // more expensive
    }
}
