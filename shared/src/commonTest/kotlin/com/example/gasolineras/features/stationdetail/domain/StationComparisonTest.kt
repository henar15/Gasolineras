package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StationComparisonTest {

    private fun item(id: String, price: Double) = StationItem(
        station = testStation(id, prices = mapOf(FuelType.GASOLINE_95_E5 to price)),
        price = price,
        distanceKm = 1.0
    )

    private fun around(vararg prices: Double): List<StationItem> =
        prices.mapIndexed { i, price -> item("s$i", price) }

    private val fuel = FuelType.GASOLINE_95_E5

    @Test
    fun `given the station is among the results when comparing then its rank and the cheapest are reported`() {
        // GIVEN: prices 1.50 1.60 1.70 1.80 and the station is the 3rd (1.70)
        val results = around(1.50, 1.60, 1.70, 1.80)
        val station = results[2].station

        // WHEN
        val comparison = compareStation(station, fuel, average = null, results = results, resultsFuel = fuel)

        // THEN
        assertEquals(1.70, comparison.price)
        assertEquals(3, comparison.rank)
        assertEquals(4, comparison.total)
        assertEquals("s0", comparison.cheapest?.station?.id)
    }

    @Test
    fun `given four or more results when the station is in the cheapest quarter then it is cheap`() {
        val results = around(1.50, 1.60, 1.70, 1.80)

        val comparison = compareStation(results[0].station, fuel, null, results, fuel)

        assertEquals(PriceLevel.CHEAP, comparison.level)
    }

    @Test
    fun `given four or more results when the station is in the dearest quarter then it is expensive`() {
        val results = around(1.50, 1.60, 1.70, 1.80)

        val comparison = compareStation(results[3].station, fuel, null, results, fuel)

        assertEquals(PriceLevel.EXPENSIVE, comparison.level)
    }

    @Test
    fun `given four or more results when the station is in the middle then it is normal`() {
        val results = around(1.50, 1.60, 1.70, 1.80, 1.90, 2.00, 2.10, 2.20)

        val comparison = compareStation(results[3].station, fuel, null, results, fuel)

        assertEquals(PriceLevel.NORMAL, comparison.level)
    }

    @Test
    fun `given another fuel than the explored one when comparing then there is no ranking and the average decides`() {
        // GIVEN: the station sells diesel at 1.60; the province average is 1.50
        val station = testStation("x", prices = mapOf(FuelType.DIESEL_A to 1.60))
        val results = around(1.50, 1.60, 1.70, 1.80)

        // WHEN
        val comparison = compareStation(
            station, FuelType.DIESEL_A, ProvincialAverage(1.50, samples = 10), results, resultsFuel = fuel
        )

        // THEN
        assertNull(comparison.rank)
        assertEquals(0, comparison.total)
        assertEquals(PriceLevel.EXPENSIVE, comparison.level)
    }

    @Test
    fun `given a price within the tolerance of the average when comparing without ranking then it is normal`() {
        val station = testStation("x", prices = mapOf(fuel to 1.502))

        val comparison = compareStation(station, fuel, ProvincialAverage(1.50, 10), emptyList(), fuel)

        assertEquals(PriceLevel.NORMAL, comparison.level)
    }

    @Test
    fun `given a price clearly below the average when comparing without ranking then it is cheap`() {
        val station = testStation("x", prices = mapOf(fuel to 1.40))

        val comparison = compareStation(station, fuel, ProvincialAverage(1.50, 10), emptyList(), fuel)

        assertEquals(PriceLevel.CHEAP, comparison.level)
    }

    @Test
    fun `given the station is not among the results when comparing then it has no rank`() {
        val results = around(1.50, 1.60, 1.70, 1.80)
        val station = testStation("other", prices = mapOf(fuel to 1.65))

        val comparison = compareStation(station, fuel, null, results, fuel)

        assertNull(comparison.rank)
        assertNull(comparison.cheapest)
    }

    @Test
    fun `given a station without the fuel when comparing then there is no price and the level is normal`() {
        val station = testStation("x", prices = mapOf(FuelType.DIESEL_A to 1.60))

        val comparison = compareStation(station, fuel, null, emptyList(), fuel)

        assertNull(comparison.price)
        assertEquals(PriceLevel.NORMAL, comparison.level)
    }

    @Test
    fun `given fewer than four results when the station is ranked then the level comes from the average`() {
        val results = around(1.50, 1.60, 1.70)

        val comparison = compareStation(results[0].station, fuel, null, results, fuel)

        assertEquals(1, comparison.rank)
        assertEquals(PriceLevel.NORMAL, comparison.level)
    }
}
