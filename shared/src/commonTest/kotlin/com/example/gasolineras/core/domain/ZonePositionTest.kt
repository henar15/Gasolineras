package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ZonePositionTest {
    private val zone = Zone(listOf(1.5, 1.5, 1.6, 1.6, 1.7, 1.7, 1.8, 1.9))

    @Test
    fun `given a price tied with the minimum when asking its position then it is the cheapest`() {
        assertEquals(ZonePosition(rank = 1, total = 8, tiedWith = 1, word = PriceWord.CHEAPEST), zone.positionOf(1.5))
    }

    @Test
    fun `given a price in the lower quartile when asking its position then it is cheap and ranked after the lower`() {
        assertEquals(ZonePosition(rank = 3, total = 8, tiedWith = 1, word = PriceWord.CHEAP), zone.positionOf(1.6))
    }

    @Test
    fun `given a price between the quartiles when asking its position then it is average`() {
        assertEquals(PriceWord.AVERAGE, zone.positionOf(1.7)?.word)
    }

    @Test
    fun `given a price in the upper quartile when asking its position then it is expensive`() {
        assertEquals(ZonePosition(rank = 7, total = 8, tiedWith = 0, word = PriceWord.EXPENSIVE), zone.positionOf(1.8))
        assertEquals(ZonePosition(rank = 8, total = 8, tiedWith = 0, word = PriceWord.EXPENSIVE), zone.positionOf(1.9))
    }

    @Test
    fun `given prices that differ below a thousandth when asking its position then they tie`() {
        assertEquals(1, zone.positionOf(1.5000000001)?.tiedWith)
    }

    @Test
    fun `given a price outside the zone when asking its position then it is ranked against the zone`() {
        assertEquals(ZonePosition(rank = 9, total = 8, tiedWith = 0, word = PriceWord.EXPENSIVE), zone.positionOf(2.5))
        assertEquals(ZonePosition(rank = 1, total = 8, tiedWith = 0, word = PriceWord.CHEAPEST), zone.positionOf(1.2))
    }

    @Test
    fun `given every price equal when asking its position then all are the cheapest`() {
        val flat = Zone(listOf(1.6, 1.6, 1.6))
        assertEquals(ZonePosition(rank = 1, total = 3, tiedWith = 2, word = PriceWord.CHEAPEST), flat.positionOf(1.6))
    }

    @Test
    fun `given the same prices in another order when comparing zones then they are equal`() {
        assertEquals(Zone(listOf(1.6, 1.5, 1.7)), Zone(listOf(1.7, 1.6, 1.5)))
        assertEquals(Zone(listOf(1.6, 1.5)).hashCode(), Zone(listOf(1.5, 1.6)).hashCode())
        assertNotEquals(Zone(listOf(1.6, 1.5)), Zone(listOf(1.6, 1.7)))
    }

    @Test
    fun `given an empty zone when asking a position then there is none`() {
        assertNull(Zone(emptyList()).positionOf(1.6))
    }
}
