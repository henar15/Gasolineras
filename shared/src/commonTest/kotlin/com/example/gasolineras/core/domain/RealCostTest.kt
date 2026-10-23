package com.example.gasolineras.core.domain

import com.example.gasolineras.core.utils.distanceKm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RealCostTest {
    private fun rep(liters: Double, fuel: FuelType = FuelType.GASOLINE_95_E5) = Refuel(
        id = "$fuel-$liters", dateMs = 0, fuel = fuel, liters = liters, pricePerLiter = 1.7
    )

    @Test
    fun `given too few refuels when computing typical liters then it uses seventy percent of the tank`() {
        assertEquals(35.0, typicalLiters(emptyList(), tank = 50), 1e-9)
        assertEquals(35.0, typicalLiters(listOf(rep(20.0)), tank = 50), 1e-9)
    }

    @Test
    fun `given two or more refuels when computing typical liters then it is their average`() {
        assertEquals(30.0, typicalLiters(listOf(rep(20.0), rep(40.0)), tank = 50), 1e-9)
    }

    @Test
    fun `given refuels of several fuels when computing typical liters then it averages all of them`() {
        // GIVEN
        val refuels = listOf(
            rep(30.0, FuelType.LPG),
            rep(34.0, FuelType.LPG),
            rep(45.0, FuelType.GASOLINE_95_E5)
        )

        // WHEN
        val liters = typicalLiters(refuels, tank = 50)

        // THEN
        assertEquals(36.333333333, liters, 1e-6)
    }

    @Test
    fun `given a refuel and a detour when computing real cost then both are added using road distance`() {
        // 1,70 × 35 + 1,70 × 6/100 × 2 km × 2 × 1,3 = 59,5 + 0,5304
        assertEquals(60.0304, realCost(price = 1.70, distanceKm = 2.0, liters = 35.0, consumptionL100 = 6.0), 1e-4)
    }

    @Test
    fun `given a small price gap when computing savings then they show only above ten cents`() {
        assertNull(savingsVersus(reference = 60.00, cost = 59.95))
        assertEquals(2.10, savingsVersus(reference = 60.00, cost = 57.90)!!, 1e-9)
        assertEquals(-0.80, savingsVersus(reference = 60.00, cost = 60.80)!!, 1e-9)
    }

    @Test
    fun `given a far station cheaper by one cent when comparing then it does not pay off`() {
        val nearest = realCost(1.700, 0.5, 35.0, 6.0)
        val far = realCost(1.690, 9.8, 35.0, 6.0)
        assertTrue(far > nearest, "a 9,8 km por 1 céntimo debe salir más cara")
    }
}
