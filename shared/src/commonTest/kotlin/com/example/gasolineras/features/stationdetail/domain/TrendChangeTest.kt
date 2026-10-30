package com.example.gasolineras.features.stationdetail.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A-22: the 30-day trend is said as what happened (went down or up by how much, or stayed), not a bare amount. */
class TrendChangeTest {
    private fun points(vararg prices: Double) =
        prices.mapIndexed { i, price -> PricePoint(LocalDate(2026, 10, 1 + i), price) }

    @Test
    fun `given a price that went down when reading the trend then it is a fall of the difference`() {
        val change = trendChange(points(1.830, 1.700, 1.600))
        assertEquals(TrendDirection.DOWN, change?.direction)
        assertEquals(0.230, change?.amount ?: 0.0, 1e-9)
    }

    @Test
    fun `given a price that went up when reading the trend then it is a rise of the difference`() {
        val change = trendChange(points(1.500, 1.620))
        assertEquals(TrendDirection.UP, change?.direction)
        assertEquals(0.120, change?.amount ?: 0.0, 1e-9)
    }

    @Test
    fun `given a change below half a thousandth when reading the trend then it is stable`() {
        assertEquals(TrendChange(TrendDirection.STABLE, 0.0), trendChange(points(1.600, 1.700, 1.6042)))
    }

    @Test
    fun `given fewer than two points when reading the trend then there is none`() {
        assertNull(trendChange(points(1.600)))
        assertNull(trendChange(emptyList()))
    }
}
