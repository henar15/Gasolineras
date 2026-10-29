package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class FuelFamilyTest {
    @Test
    fun `given every gasoline when asking its family then it is gasoline`() {
        val gasolines = listOf(
            FuelType.GASOLINE_95_E5, FuelType.GASOLINE_95_E10, FuelType.GASOLINE_95_E5_PREMIUM,
            FuelType.GASOLINE_95_E25, FuelType.GASOLINE_95_E85, FuelType.GASOLINE_98_E5,
            FuelType.GASOLINE_98_E10, FuelType.RENEWABLE_GASOLINE, FuelType.BIOETHANOL
        )

        gasolines.forEach { assertEquals(FuelFamily.GASOLINE, it.family, "$it") }
    }

    @Test
    fun `given the fuels flagged as diesel when asking their family then they are diesel and no other is`() {
        FuelType.entries.forEach { fuel ->
            assertEquals(fuel.isDiesel, fuel.family == FuelFamily.DIESEL, "$fuel")
        }
    }

    @Test
    fun `given the fuels sold by the kilo when asking their family then they are gas`() {
        FuelType.entries.filter { it.priceUnit == PriceUnit.PER_KILOGRAM }.forEach {
            assertEquals(FuelFamily.GAS, it.family, "$it")
        }
        assertEquals(FuelFamily.GAS, FuelType.LPG.family)
    }

    @Test
    fun `given AdBlue methanol and ammonia when asking their family then they are other`() {
        listOf(FuelType.ADBLUE, FuelType.METHANOL, FuelType.AMMONIA).forEach {
            assertEquals(FuelFamily.OTHER, it.family, "$it")
        }
    }

    @Test
    fun `given all the fuels when asking their family then each family is used`() {
        assertEquals(FuelFamily.entries.toSet(), FuelType.entries.map { it.family }.toSet())
    }
}
