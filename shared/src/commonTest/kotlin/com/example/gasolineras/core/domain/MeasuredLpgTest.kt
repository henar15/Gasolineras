package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeasuredLpgTest {

    private fun lpg(km: Int, liters: Double) = Refuel(
        id = km.toString(), dateMs = km.toLong(), fuel = FuelType.LPG, liters = liters, pricePerLiter = 0.9,
        odometerKm = km, full = true
    )

    private val bifuel = Vehicle(bifuelLpg = true, lpgConsumptionL100 = 7.5)

    @Test
    fun `given two full LPG refuels when measuring then it is the LPG burned per 100 km between them`() {
        // GIVEN: 32 L of LPG over 400 km
        val refuels = listOf(lpg(10_000, 30.0), lpg(10_400, 32.0))

        // WHEN
        val measured = measuredLpgL100(refuels)

        // THEN
        assertEquals(8.0, measured)
    }

    @Test
    fun `given a single LPG refuel when measuring then there is no measure`() {
        assertNull(measuredLpgL100(listOf(lpg(10_000, 30.0))))
    }

    @Test
    fun `given a measured LPG consumption on a bifuel when applying it then the car uses it`() {
        // WHEN
        val car = bifuel.withMeasuredLpg(8.0)

        // THEN
        assertEquals(bifuel.copy(lpgConsumptionL100 = 8.0), car)
    }

    @Test
    fun `given no measure when applying it then the car keeps its data`() {
        assertEquals(bifuel, bifuel.withMeasuredLpg(null))
    }

    @Test
    fun `given a car without LPG when applying a measure then the car keeps its data`() {
        val car = Vehicle()

        assertEquals(car, car.withMeasuredLpg(8.0))
    }

    @Test
    fun `given an implausible measure when applying it then the car keeps its data`() {
        // GIVEN: a half-tank logged as full gives 2 L/100 km, out of the LPG consumption range
        val low = bifuel.withMeasuredLpg(2.0)
        val high = bifuel.withMeasuredLpg(25.0)

        // THEN
        assertEquals(bifuel, low)
        assertEquals(bifuel, high)
    }
}
