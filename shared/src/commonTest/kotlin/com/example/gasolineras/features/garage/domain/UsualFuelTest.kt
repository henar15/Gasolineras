package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import kotlin.test.Test
import kotlin.test.assertEquals

class UsualFuelTest {

    private val gasoline = Vehicle(baseFuel = FuelType.GASOLINE_95_E5)
    private val bifuel = gasoline.withBifuel(true)

    @Test
    fun `given a gasoline car when the bifuel is switched on then Explore opens on LPG`() {
        assertEquals(FuelType.LPG, searchFuelAfter(gasoline, bifuel, FuelType.GASOLINE_95_E5))
    }

    @Test
    fun `given a diesel car when the bifuel is switched on then Explore opens on LPG`() {
        // GIVEN
        val diesel = Vehicle(baseFuel = FuelType.DIESEL_A)

        // WHEN
        val fuel = searchFuelAfter(diesel, diesel.withBifuel(true), FuelType.DIESEL_A)

        // THEN
        assertEquals(FuelType.LPG, fuel)
    }

    @Test
    fun `given a bifuel on its gasoline when the base fuel changes then the usual fuel follows it`() {
        // WHEN
        val fuel = searchFuelAfter(bifuel, bifuel.withBaseFuel(FuelType.GASOLINE_98_E5), FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(FuelType.GASOLINE_98_E5, fuel)
    }

    @Test
    fun `given a bifuel on LPG when the base fuel changes then it stays on LPG`() {
        val fuel = searchFuelAfter(bifuel, bifuel.withBaseFuel(FuelType.GASOLINE_98_E5), FuelType.LPG)

        assertEquals(FuelType.LPG, fuel)
    }

    @Test
    fun `given a bifuel on LPG when the bifuel is switched off then Explore opens on its gasoline`() {
        assertEquals(FuelType.GASOLINE_95_E5, searchFuelAfter(bifuel, bifuel.withBifuel(false), FuelType.LPG))
    }

    @Test
    fun `given a bifuel on its gasoline when the bifuel is switched off then the usual fuel stays`() {
        val fuel = searchFuelAfter(bifuel, bifuel.withBifuel(false), FuelType.GASOLINE_95_E5)

        assertEquals(FuelType.GASOLINE_95_E5, fuel)
    }

    @Test
    fun `given a car when only the tank changes then the usual fuel stays`() {
        val fuel = searchFuelAfter(gasoline, gasoline.copy(tankLiters = 60), FuelType.DIESEL_A)

        assertEquals(FuelType.DIESEL_A, fuel)
    }
}
