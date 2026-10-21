package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PriceBandsTest {

    @Test
    fun `given no prices when computing the bands then both limits are missing`() {
        // WHEN
        val bands = priceBands(emptyList())

        // THEN
        assertNull(bands.cheap)
        assertNull(bands.expensive)
    }

    @Test
    fun `given eight prices in any order when computing the bands then the quartiles of the sorted prices are used`() {
        // GIVEN
        val prices = listOf(1.8, 1.2, 1.5, 1.3, 1.6, 1.4, 1.7, 1.1)

        // WHEN
        val bands = priceBands(prices)

        // THEN: sorted = 1.1 1.2 1.3 1.4 1.5 1.6 1.7 1.8; indexes 2 and 6
        assertEquals(1.3, bands.cheap)
        assertEquals(1.7, bands.expensive)
    }

    @Test
    fun `given a single price when computing the bands then both limits are that price`() {
        // WHEN
        val bands = priceBands(listOf(1.5))

        // THEN
        assertEquals(1.5, bands.cheap)
        assertEquals(1.5, bands.expensive)
    }
}
