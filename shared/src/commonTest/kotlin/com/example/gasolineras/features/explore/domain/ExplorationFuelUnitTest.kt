package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.realCost
import com.example.gasolineras.testing.testStation
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Real cost, savings and ordering by "best" depend on the unit of the fuel: only fuels sold by the liter have them. */
class ExplorationFuelUnitTest {

    // Madrid, Puerta del Sol. 0.01 degrees of latitude ~ 1.11 km.
    private val sun = LocationState.Available(40.4168, -3.7038)
    private val now = LocalDateTime(2026, 10, 23, 12, 0)
    private val vehicle = Vehicle(consumptionL100 = 7.0)

    private fun station(id: String, fuel: FuelType, price: Double, dLat: Double): Station = testStation(
        id = id,
        latitude = sun.latitude + dLat,
        longitude = sun.longitude,
        prices = mapOf(fuel to price)
    )

    private fun exploreFuel(stations: List<Station>, fuel: FuelType, sortOrder: SortOrder = SortOrder.BEST) = explore(
        stations = stations,
        filters = Filters(fuel = fuel, sortOrder = sortOrder, radiusKm = null, vehicle = vehicle),
        location = sun,
        typicalLiters = LITERS,
        now = now
    )

    // The far one is cheaper by 2 cents per unit, but the nearest one wins once the detour is counted.
    private fun threeStations(fuel: FuelType) = listOf(
        station("far-cheap", fuel, 1.000, 0.11),
        station("near", fuel, 1.020, 0.01),
        station("middle", fuel, 1.010, 0.05)
    )

    @Test
    fun `given a fuel sold by the kilo when exploring then no result has real cost nor savings nor reference`() {
        // GIVEN
        val stations = threeStations(FuelType.CNG)

        // WHEN
        val exploration = exploreFuel(stations, FuelType.CNG)

        // THEN
        assertEquals(3, exploration.results.size)
        assertTrue(exploration.results.all { it.realCost == null })
        assertTrue(exploration.results.all { it.savings == null })
        assertFalse(exploration.results.any { it.isReference })
    }

    @Test
    fun `given a fuel sold by the kilo when sorting by best then the order is by price`() {
        // GIVEN
        val stations = threeStations(FuelType.CNG)

        // WHEN
        val exploration = exploreFuel(stations, FuelType.CNG, SortOrder.BEST)

        // THEN
        assertEquals(listOf("far-cheap", "middle", "near"), exploration.results.map { it.station.id })
    }

    @Test
    fun `given a fuel sold by the kilo and equal prices when sorting by best then the nearest goes first`() {
        // GIVEN
        val stations = listOf(
            station("far", FuelType.HYDROGEN, 10.0, 0.11),
            station("near", FuelType.HYDROGEN, 10.0, 0.01),
            station("middle", FuelType.HYDROGEN, 10.0, 0.05)
        )

        // WHEN
        val exploration = exploreFuel(stations, FuelType.HYDROGEN, SortOrder.BEST)

        // THEN
        assertEquals(listOf("near", "middle", "far"), exploration.results.map { it.station.id })
    }

    @Test
    fun `given gasoline when exploring then the real cost is the current one and the nearest open is the reference`() {
        // GIVEN
        val stations = threeStations(FuelType.GASOLINE_95_E5)

        // WHEN
        val exploration = exploreFuel(stations, FuelType.GASOLINE_95_E5)

        // THEN
        exploration.results.forEach { item ->
            val distance = assertNotNull(item.distanceKm)
            assertEquals(realCost(item.price, distance, LITERS, vehicle.consumptionL100), item.realCost)
        }
        assertEquals(listOf("near"), exploration.results.filter { it.isReference }.map { it.station.id })
    }

    @Test
    fun `given gasoline when sorting by best then the order is by real cost`() {
        // GIVEN
        val stations = threeStations(FuelType.GASOLINE_95_E5)

        // WHEN
        val exploration = exploreFuel(stations, FuelType.GASOLINE_95_E5, SortOrder.BEST)

        // THEN
        assertEquals(listOf("near", "middle", "far-cheap"), exploration.results.map { it.station.id })
        assertNotNull(exploration.results.last().savings)
    }

    @Test
    fun `given LPG when exploring then the real cost is the current one and best sorts by it`() {
        // GIVEN
        val stations = threeStations(FuelType.LPG)

        // WHEN
        val exploration = exploreFuel(stations, FuelType.LPG, SortOrder.BEST)

        // THEN
        exploration.results.forEach { item ->
            val distance = assertNotNull(item.distanceKm)
            assertEquals(realCost(item.price, distance, LITERS, vehicle.consumptionL100), item.realCost)
        }
        assertEquals(listOf("near", "middle", "far-cheap"), exploration.results.map { it.station.id })
    }

    @Test
    fun `given LPG and a bifuel profile when exploring then the real cost still uses the base consumption`() {
        // GIVEN
        val bifuel = Vehicle(consumptionL100 = 6.0, bifuelLpg = true, lpgConsumptionL100 = 7.5)
        val stations = threeStations(FuelType.LPG)

        // WHEN
        val exploration = explore(
            stations = stations,
            filters = Filters(fuel = FuelType.LPG, sortOrder = SortOrder.BEST, radiusKm = null, vehicle = bifuel),
            location = sun,
            typicalLiters = LITERS,
            now = now
        )

        // THEN
        exploration.results.forEach { item ->
            val distance = assertNotNull(item.distanceKm)
            assertEquals(realCost(item.price, distance, LITERS, 6.0), item.realCost)
        }
    }

    @Test
    fun `given no location and gasoline when exploring then there is no real cost`() {
        // WHEN
        val exploration = explore(
            stations = threeStations(FuelType.GASOLINE_95_E5),
            filters = Filters(fuel = FuelType.GASOLINE_95_E5, vehicle = vehicle),
            location = LocationState.Denied,
            typicalLiters = LITERS,
            now = now
        )

        // THEN
        assertTrue(exploration.results.all { it.realCost == null })
        assertNull(exploration.results.first().savings)
    }

    private companion object {
        const val LITERS = 40.0
    }
}
