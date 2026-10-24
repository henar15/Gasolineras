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

    private val gasolineCar = Vehicle(tankLiters = 50)
    private val bifuelCar = Vehicle(tankLiters = 50, bifuelLpg = true, lpgTankLiters = 40)

    @Test
    fun `given too few refuels when computing typical liters then it uses seventy percent of the fill`() {
        // WHEN
        val none = typicalLiters(emptyList(), FuelType.GASOLINE_95_E5, gasolineCar)
        val one = typicalLiters(listOf(rep(20.0)), FuelType.GASOLINE_95_E5, gasolineCar)

        // THEN
        assertEquals(35.0, none, 1e-9)
        assertEquals(35.0, one, 1e-9)
    }

    @Test
    fun `given two or more refuels when computing typical liters then it is their average`() {
        // WHEN
        val liters = typicalLiters(listOf(rep(20.0), rep(40.0)), FuelType.GASOLINE_95_E5, gasolineCar)

        // THEN
        assertEquals(30.0, liters, 1e-9)
    }

    @Test
    fun `given LPG refuels of a bifuel when computing typical liters for LPG then gasoline ones are ignored`() {
        // GIVEN
        val refuels = listOf(
            rep(30.0, FuelType.LPG),
            rep(34.0, FuelType.LPG),
            rep(45.0, FuelType.GASOLINE_95_E5)
        )

        // WHEN
        val liters = typicalLiters(refuels, FuelType.LPG, bifuelCar)

        // THEN
        assertEquals(32.0, liters, 1e-9)
    }

    @Test
    fun `given a single LPG refuel of a bifuel when computing typical liters for LPG then it uses seventy percent of the usable tank`() {
        // GIVEN
        val refuels = listOf(rep(30.0, FuelType.LPG), rep(45.0, FuelType.GASOLINE_95_E5), rep(44.0))

        // WHEN
        val liters = typicalLiters(refuels, FuelType.LPG, bifuelCar)

        // THEN
        assertEquals(22.4, liters, 1e-9)
    }

    @Test
    fun `given refuels of another gasoline when computing typical liters then the history is kept`() {
        // GIVEN
        val refuels = listOf(rep(40.0, FuelType.GASOLINE_95_E5), rep(44.0, FuelType.GASOLINE_95_E5))

        // WHEN
        val liters = typicalLiters(refuels, FuelType.GASOLINE_95_E10, gasolineCar)

        // THEN
        assertEquals(42.0, liters, 1e-9)
    }

    @Test
    fun `given LPG and gasoline refuels of a bifuel when computing typical liters for gasoline then LPG ones are ignored`() {
        // GIVEN
        val refuels = listOf(
            rep(30.0, FuelType.LPG),
            rep(34.0, FuelType.LPG),
            rep(40.0, FuelType.GASOLINE_95_E5),
            rep(44.0, FuelType.GASOLINE_95_E5)
        )

        // WHEN
        val liters = typicalLiters(refuels, FuelType.GASOLINE_95_E5, bifuelCar)

        // THEN
        assertEquals(42.0, liters, 1e-9)
    }

    @Test
    fun `given a car without LPG when computing typical liters then LPG refuels count like any other`() {
        // GIVEN
        val refuels = listOf(rep(20.0, FuelType.LPG), rep(40.0, FuelType.LPG))

        // WHEN
        val liters = typicalLiters(refuels, FuelType.LPG, gasolineCar)

        // THEN
        assertEquals(30.0, liters, 1e-9)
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
