package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PriceUnitTest {

    private val expectedUnits: Map<FuelType, PriceUnit> = mapOf(
        FuelType.GASOLINE_95_E5 to PriceUnit.PER_LITER,
        FuelType.GASOLINE_95_E10 to PriceUnit.PER_LITER,
        FuelType.GASOLINE_95_E5_PREMIUM to PriceUnit.PER_LITER,
        FuelType.GASOLINE_95_E25 to PriceUnit.PER_LITER,
        FuelType.GASOLINE_95_E85 to PriceUnit.PER_LITER,
        FuelType.GASOLINE_98_E5 to PriceUnit.PER_LITER,
        FuelType.GASOLINE_98_E10 to PriceUnit.PER_LITER,
        FuelType.RENEWABLE_GASOLINE to PriceUnit.PER_LITER,
        FuelType.DIESEL_A to PriceUnit.PER_LITER,
        FuelType.DIESEL_PREMIUM to PriceUnit.PER_LITER,
        FuelType.DIESEL_B to PriceUnit.PER_LITER,
        FuelType.RENEWABLE_DIESEL to PriceUnit.PER_LITER,
        FuelType.BIODIESEL to PriceUnit.PER_LITER,
        FuelType.LPG to PriceUnit.PER_LITER,
        FuelType.CNG to PriceUnit.PER_KILOGRAM,
        FuelType.LNG to PriceUnit.PER_KILOGRAM,
        FuelType.BIOGAS_CNG to PriceUnit.PER_KILOGRAM,
        FuelType.BIOGAS_LNG to PriceUnit.PER_KILOGRAM,
        FuelType.BIOETHANOL to PriceUnit.PER_LITER,
        FuelType.HYDROGEN to PriceUnit.PER_KILOGRAM,
        FuelType.METHANOL to PriceUnit.PER_LITER,
        FuelType.AMMONIA to PriceUnit.PER_LITER,
        FuelType.ADBLUE to PriceUnit.PER_LITER
    )

    @Test
    fun `given the expected table when compared with all fuels then it covers every fuel`() {
        // GIVEN
        val allFuels = FuelType.entries.toSet()

        // WHEN
        val covered = expectedUnits.keys

        // THEN
        assertEquals(allFuels, covered)
    }

    @Test
    fun `given every fuel when asking its price unit then each one matches the table`() {
        // GIVEN
        val expected = expectedUnits

        // WHEN
        val actual = FuelType.entries.associateWith { it.priceUnit }

        // THEN
        assertEquals(expected, actual)
    }

    @Test
    fun `given every fuel when asking if it is sold by liter then it is true only for per-liter fuels`() {
        // GIVEN
        val expected = expectedUnits.mapValues { (_, unit) -> unit == PriceUnit.PER_LITER }

        // WHEN
        val actual = FuelType.entries.associateWith { it.isSoldByLiter }

        // THEN
        assertEquals(expected, actual)
    }

    @Test
    fun `given gasoline when filling a 50 liter tank then it fills 50 liters`() {
        // GIVEN
        val fuel = FuelType.GASOLINE_95_E5

        // WHEN
        val liters = fuel.fillLiters(50)

        // THEN
        assertEquals(50, liters)
    }

    @Test
    fun `given natural gas when filling a 50 liter tank then it fills 0 liters`() {
        // GIVEN
        val fuel = FuelType.CNG

        // WHEN
        val liters = fuel.fillLiters(50)

        // THEN
        assertEquals(0, liters)
    }

    @Test
    fun `given lpg when filling a 50 liter tank then it fills 50 liters`() {
        // GIVEN
        val fuel = FuelType.LPG

        // WHEN
        val liters = fuel.fillLiters(50)

        // THEN
        assertEquals(50, liters)
    }

    @Test
    fun `given a vehicle when filling with gasoline then it fills its tank liters`() {
        // GIVEN
        val vehicle = Vehicle()

        // WHEN
        val liters = vehicle.fillLitersFor(FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(vehicle.tankLiters, liters)
    }

    @Test
    fun `given a vehicle when filling with natural gas then it fills 0 liters`() {
        // GIVEN
        val vehicle = Vehicle()

        // WHEN
        val liters = vehicle.fillLitersFor(FuelType.CNG)

        // THEN
        assertEquals(0, liters)
    }

    @Test
    fun `given a vehicle when filling with lpg then it fills its tank liters`() {
        // GIVEN
        val vehicle = Vehicle()

        // WHEN
        val liters = vehicle.fillLitersFor(FuelType.LPG)

        // THEN
        assertEquals(vehicle.tankLiters, liters)
    }

    @Test
    fun `given a bifuel when filling with lpg then it fills the usable liters of the lpg tank`() {
        // GIVEN
        val vehicle = Vehicle(bifuelLpg = true, lpgTankLiters = 40)

        // WHEN
        val liters = vehicle.fillLitersFor(FuelType.LPG)

        // THEN
        assertEquals(32, liters)
    }

    @Test
    fun `given a bifuel when filling with gasoline then it fills the base tank`() {
        // GIVEN
        val vehicle = Vehicle(tankLiters = 50, bifuelLpg = true, lpgTankLiters = 40)

        // WHEN
        val liters = vehicle.fillLitersFor(FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(50, liters)
    }
}
