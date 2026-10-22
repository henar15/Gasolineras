package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StationComparisonTest {

    private val fuel = FuelType.GASOLINE_95_E5

    private fun station(id: String, price: Double, province: String = "MADRID", sold: FuelType = fuel) =
        testStation(id, province = province, prices = mapOf(sold to price))

    private fun around(vararg prices: Double): List<Station> =
        prices.mapIndexed { i, price -> station("s$i", price) }

    private fun compare(
        station: Station,
        candidates: List<Station>,
        average: ProvincialAverage? = null,
        comparedFuel: FuelType = fuel
    ) = compareStation(station, comparedFuel, average, candidates) { 1.0 }

    @Test
    fun `given the station is among the candidates when comparing then its rank and the cheapest are reported`() {
        // GIVEN: prices 1.50 1.60 1.70 1.80 and the station is the 3rd (1.70)
        val candidates = around(1.50, 1.60, 1.70, 1.80)

        // WHEN
        val comparison = compare(candidates[2], candidates)

        // THEN
        assertEquals(1.70, comparison.price)
        assertEquals(3, comparison.rank)
        assertEquals(4, comparison.total)
        assertEquals("s0", comparison.cheapest?.station?.id)
        assertEquals(1.0, comparison.cheapest?.distanceKm)
    }

    @Test
    fun `given two stations tied at the lowest price when comparing the second then it is cheapest itself`() {
        // GIVEN: s0 and s1 both at 1.50; the station under comparison is the second of the tie
        val candidates = around(1.50, 1.50, 1.70, 1.80)

        // WHEN
        val comparison = compare(candidates[1], candidates)

        // THEN: no "costs 0.000 less than the other" line can be built: the cheapest is the station itself
        assertEquals(1, comparison.rank)
        assertEquals("s1", comparison.cheapest?.station?.id)
    }

    @Test
    fun `given a tie above the lowest price when comparing then both share the rank`() {
        val candidates = around(1.50, 1.60, 1.60, 1.80)

        val comparison = compare(candidates[2], candidates)

        assertEquals(2, comparison.rank)
        assertEquals("s0", comparison.cheapest?.station?.id)
    }

    @Test
    fun `given stations of another province or without the fuel when comparing then they are ignored`() {
        // GIVEN: the compared station plus a cheaper one in Madrid and noise that must not count
        val target = station("t", 1.70)
        val candidates = listOf(
            target,
            station("m", 1.60),
            station("far", 1.00, province = "SEVILLA"),
            station("diesel", 0.90, sold = FuelType.DIESEL_A)
        )

        // WHEN
        val comparison = compare(target, candidates)

        // THEN
        assertEquals(2, comparison.rank)
        assertEquals(2, comparison.total)
        assertEquals("m", comparison.cheapest?.station?.id)
    }

    @Test
    fun `given another fuel than the one first explored when comparing then the candidates of that fuel rank it`() {
        // GIVEN: diesel is compared and three more Madrid stations sell it
        val target = station("t", 1.60, sold = FuelType.DIESEL_A)
        val candidates = listOf(target) + listOf(1.40, 1.45, 1.50).mapIndexed { i, p ->
            station("d$i", p, sold = FuelType.DIESEL_A)
        }

        // WHEN
        val comparison = compare(target, candidates, ProvincialAverage(1.50, 10), FuelType.DIESEL_A)

        // THEN
        assertEquals(4, comparison.rank)
        assertEquals(PriceLevel.EXPENSIVE, comparison.level)
    }

    @Test
    fun `given four or more candidates when the station is in the cheapest quarter then it is cheap`() {
        val candidates = around(1.50, 1.60, 1.70, 1.80)

        assertEquals(PriceLevel.CHEAP, compare(candidates[0], candidates).level)
    }

    @Test
    fun `given four or more candidates when the station is in the dearest quarter then it is expensive`() {
        val candidates = around(1.50, 1.60, 1.70, 1.80)

        assertEquals(PriceLevel.EXPENSIVE, compare(candidates[3], candidates).level)
    }

    @Test
    fun `given four or more candidates when the station is in the middle then it is normal`() {
        val candidates = around(1.50, 1.60, 1.70, 1.80, 1.90, 2.00, 2.10, 2.20)

        assertEquals(PriceLevel.NORMAL, compare(candidates[3], candidates).level)
    }

    @Test
    fun `given a price within the tolerance of the average when comparing without ranking then it is normal`() {
        val station = station("x", 1.502)

        assertEquals(PriceLevel.NORMAL, compare(station, emptyList(), ProvincialAverage(1.50, 10)).level)
    }

    @Test
    fun `given a price clearly below the average when comparing without ranking then it is cheap`() {
        val station = station("x", 1.40)

        assertEquals(PriceLevel.CHEAP, compare(station, emptyList(), ProvincialAverage(1.50, 10)).level)
    }

    @Test
    fun `given the station is not among the candidates when comparing then it has no rank`() {
        val candidates = around(1.50, 1.60, 1.70, 1.80)
        val station = station("other", 1.65)

        val comparison = compare(station, candidates)

        assertNull(comparison.rank)
        assertNull(comparison.cheapest)
    }

    @Test
    fun `given a station without the fuel when comparing then there is no price and the level is normal`() {
        val station = station("x", 1.60, sold = FuelType.DIESEL_A)

        val comparison = compare(station, emptyList())

        assertNull(comparison.price)
        assertEquals(PriceLevel.NORMAL, comparison.level)
    }

    @Test
    fun `given fewer than four candidates when the station is ranked then the level comes from the average`() {
        val candidates = around(1.50, 1.60, 1.70)

        val comparison = compare(candidates[0], candidates)

        assertEquals(1, comparison.rank)
        assertEquals(PriceLevel.NORMAL, comparison.level)
    }
}
