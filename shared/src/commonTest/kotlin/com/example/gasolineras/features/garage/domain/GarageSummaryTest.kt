package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GarageSummaryTest {

    private fun profile(vehicle: Vehicle = Vehicle(), fuel: FuelType = FuelType.GASOLINE_95_E5) = VehicleProfile(
        id = "a", name = "Car", type = VehicleType.CAR, vehicle = vehicle, search = SearchPreferences(fuel)
    )

    private fun refuel(id: Long, day: Int, fuel: FuelType, liters: Double, price: Double, km: Int?) = Refuel(
        id = id.toString(), dateMs = 1_700_000_000_000L + day * 86_400_000L, fuel = fuel, liters = liters,
        pricePerLiter = price, odometerKm = km, full = true
    )

    @Test
    fun `given a tank and a consumption when summarizing then the theoretical range is computed`() {
        val summary = garageSummary(profile(Vehicle(tankLiters = 50, consumptionL100 = 5.0)), emptyList())

        assertEquals(1000, summary.drivingRangeKm)
    }

    @Test
    fun `given a bifuel car when summarizing then the range is the total of both tanks`() {
        // GIVEN: 833.3 km on gasoline + 32 L usable LPG at 7.5 L/100 km = 426.7 km
        val bifuel = Vehicle(tankLiters = 50, consumptionL100 = 6.0, bifuelLpg = true, lpgTankLiters = 40)

        // WHEN
        val summary = garageSummary(profile(bifuel), emptyList())

        // THEN
        assertEquals(1260, summary.drivingRangeKm)
    }

    @Test
    fun `given a bifuel with two full LPG refuels when summarizing then the range uses the measured LPG`() {
        // GIVEN: 8 L/100 km measured; 833.3 km on gasoline + 32 L usable LPG / 8 * 100 = 400 km
        val bifuel = Vehicle(tankLiters = 50, consumptionL100 = 6.0, bifuelLpg = true, lpgTankLiters = 40)
        val refuels = listOf(
            refuel(2, day = 10, FuelType.LPG, liters = 32.0, price = 0.9, km = 10_400),
            refuel(1, day = 1, FuelType.LPG, liters = 30.0, price = 0.9, km = 10_000)
        )

        // WHEN
        val summary = garageSummary(profile(bifuel), refuels)

        // THEN
        assertEquals(1233, summary.drivingRangeKm)
        assertEquals(8.0, summary.lpgConsumption?.l100)
    }

    @Test
    fun `given a bifuel without LPG refuels when summarizing then there is no measured LPG`() {
        val bifuel = Vehicle(bifuelLpg = true)

        val summary = garageSummary(profile(bifuel), emptyList())

        assertNull(summary.lpgConsumption)
    }

    @Test
    fun `given a car without LPG when summarizing then the range is that of its tank`() {
        // WHEN
        val summary = garageSummary(profile(Vehicle(tankLiters = 50, consumptionL100 = 6.0)), emptyList())

        // THEN
        assertEquals(833, summary.drivingRangeKm)
    }

    @Test
    fun `given no refuels when summarizing then there is no month or consumption or cost`() {
        val summary = garageSummary(profile(), emptyList())

        assertNull(summary.lastMonth)
        assertNull(summary.consumption)
        assertNull(summary.costPer100Km)
    }

    @Test
    fun `given full refuels with km when summarizing then consumption and cost appear`() {
        val refuels = listOf(
            refuel(2, day = 10, FuelType.GASOLINE_95_E5, liters = 35.0, price = 1.7, km = 1500),
            refuel(1, day = 0, FuelType.GASOLINE_95_E5, liters = 40.0, price = 1.6, km = 1000)
        )

        val summary = garageSummary(profile(), refuels)

        assertNotNull(summary.consumption)
        assertNotNull(summary.costPer100Km)
        assertNotNull(summary.lastMonth)
    }

    @Test
    fun `given a bifuel car when choosing the fuel for consumption then its base fuel is used`() {
        val bifuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_98_E5)
        val refuels = listOf(
            refuel(2, day = 10, FuelType.LPG, liters = 30.0, price = 1.0, km = 1500),
            refuel(1, day = 0, FuelType.LPG, liters = 30.0, price = 1.0, km = 1000)
        )

        val summary = garageSummary(profile(bifuel), refuels)

        // Only LPG refuels exist and the base fuel is a gasoline: there is nothing to compute the consumption from.
        assertNull(summary.consumption)
    }

    @Test
    fun `given refuels of another fuel when summarizing then the latest refuel fuel is used for consumption`() {
        val refuels = listOf(
            refuel(2, day = 10, FuelType.DIESEL_A, liters = 35.0, price = 1.7, km = 1500),
            refuel(1, day = 0, FuelType.DIESEL_A, liters = 40.0, price = 1.6, km = 1000)
        )

        val summary = garageSummary(profile(fuel = FuelType.GASOLINE_95_E5), refuels)

        assertNotNull(summary.consumption)
    }

    @Test
    fun `given a bifuel car with gasoline refuels when summarizing then the consumption is marked as burned with LPG`() {
        // GIVEN
        val bifuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5)
        val refuels = listOf(
            refuel(2, day = 10, FuelType.GASOLINE_95_E5, liters = 12.0, price = 1.6, km = 3000),
            refuel(1, day = 0, FuelType.GASOLINE_95_E5, liters = 40.0, price = 1.6, km = 1000)
        )

        // WHEN
        val summary = garageSummary(profile(bifuel), refuels)

        // THEN
        assertNotNull(summary.consumption)
        assertTrue(summary.consumptionWithLpg)
    }

    @Test
    fun `given a car without LPG when summarizing then the consumption is not marked as burned with LPG`() {
        // GIVEN
        val refuels = listOf(
            refuel(2, day = 10, FuelType.GASOLINE_95_E5, liters = 35.0, price = 1.7, km = 1500),
            refuel(1, day = 0, FuelType.GASOLINE_95_E5, liters = 40.0, price = 1.6, km = 1000)
        )

        // WHEN
        val summary = garageSummary(profile(), refuels)

        // THEN
        assertFalse(summary.consumptionWithLpg)
    }
}
