package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RefuelStatsTest {

    private fun refuel(id: Int, day: Int, fuel: FuelType, km: Int?) = Refuel(
        id = id.toString(), dateMs = 1_700_000_000_000L + day * 86_400_000L, fuel = fuel, liters = 40.0,
        pricePerLiter = 1.5, odometerKm = km, full = true
    )

    @Test
    fun `given no refuels when computing the stats then everything is empty`() {
        // WHEN
        val stats = refuelStats(emptyList())

        // THEN
        assertTrue(stats.consumptions.isEmpty())
        assertNull(stats.costPer100Km)
        assertTrue(stats.months.isEmpty())
    }

    @Test
    fun `given refuels of two fuels when computing the stats then each fuel appears once in order of appearance`() {
        // GIVEN
        val refuels = listOf(
            refuel(3, 20, FuelType.LPG, null),
            refuel(2, 10, FuelType.DIESEL_A, null),
            refuel(1, 0, FuelType.LPG, null)
        )

        // WHEN
        val stats = refuelStats(refuels)

        // THEN
        assertEquals(listOf(FuelType.LPG, FuelType.DIESEL_A), stats.consumptions.map { it.fuel })
    }

    @Test
    fun `given a single refuel with km when computing the stats then there is no consumption yet`() {
        val stats = refuelStats(listOf(refuel(1, 0, FuelType.DIESEL_A, 1000)))

        assertNull(stats.consumptions.single().consumption)
    }

    @Test
    fun `given two full refuels with km when computing the stats then consumption and cost appear`() {
        // GIVEN
        val refuels = listOf(
            refuel(2, 10, FuelType.DIESEL_A, 1500),
            refuel(1, 0, FuelType.DIESEL_A, 1000)
        )

        // WHEN
        val stats = refuelStats(refuels)

        // THEN
        assertNotNull(stats.consumptions.single().consumption)
        assertNotNull(stats.costPer100Km)
        assertTrue(stats.months.isNotEmpty())
    }
}
