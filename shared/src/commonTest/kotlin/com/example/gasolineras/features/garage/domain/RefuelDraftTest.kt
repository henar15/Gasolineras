package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.isSoldByLiter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RefuelDraftTest {

    private val draft = RefuelDraft(fuel = FuelType.DIESEL_A)

    private fun refuel(fuel: FuelType = FuelType.DIESEL_A, price: Double = 1.5, km: Int? = null) = Refuel(
        id = "1", dateMs = 1L, fuel = fuel, liters = 30.0, pricePerLiter = price, odometerKm = km
    )

    @Test
    fun `given a bifuel car when listing the fuels then LPG comes first and its base fuel second`() {
        // GIVEN
        val vehicle = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_98_E5)

        // WHEN
        val options = refuelFuelOptions(vehicle)

        // THEN
        assertEquals(listOf(FuelType.LPG, FuelType.GASOLINE_98_E5), options)
    }

    @Test
    fun `given a normal car when listing the fuels then only the primary fuels are offered`() {
        // WHEN
        val options = refuelFuelOptions(Vehicle())

        // THEN
        assertTrue(options.isNotEmpty())
        assertTrue(options.all { it.primary })
    }

    @Test
    fun `given any car when listing the fuels then none is sold by the kilo`() {
        // GIVEN
        val vehicles = listOf(Vehicle(), Vehicle(bifuelLpg = true), Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_98_E5))

        // WHEN
        val options = vehicles.flatMap { refuelFuelOptions(it) }

        // THEN
        assertTrue(options.isNotEmpty())
        assertTrue(options.all { it.isSoldByLiter })
    }

    @Test
    fun `given a previous refuel when starting a draft then its fuel and price are suggested`() {
        // GIVEN
        val options = listOf(FuelType.GASOLINE_95_E5, FuelType.DIESEL_A)

        // WHEN
        val started = newRefuelDraft(options, last = refuel(FuelType.DIESEL_A, price = 1.459))

        // THEN
        assertEquals(FuelType.DIESEL_A, started.fuel)
        assertEquals("1,459", started.priceText)
    }

    @Test
    fun `given a previous refuel of an unavailable fuel when starting a draft then the first option is used`() {
        // WHEN
        val started = newRefuelDraft(listOf(FuelType.LPG), last = refuel(FuelType.DIESEL_A))

        // THEN
        assertEquals(FuelType.LPG, started.fuel)
    }

    @Test
    fun `given no previous refuel when starting a draft then there is no suggested price`() {
        // WHEN
        val started = newRefuelDraft(listOf(FuelType.DIESEL_A), last = null)

        // THEN
        assertEquals("", started.priceText)
    }

    @Test
    fun `given a price when the amount changes then the liters are deduced`() {
        // WHEN
        val result = draft.copy(priceText = "1,5").withAmount("30")

        // THEN
        assertEquals("30", result.amountText)
        assertEquals("20,00", result.litersText)
    }

    @Test
    fun `given no price when the amount changes then the liters stay empty`() {
        // WHEN
        val result = draft.withAmount("30")

        // THEN
        assertEquals("", result.litersText)
    }

    @Test
    fun `given an amount when the price changes then the liters are recomputed`() {
        // WHEN
        val result = draft.copy(amountText = "30").withPrice("2")

        // THEN
        assertEquals("15,00", result.litersText)
    }

    @Test
    fun `given liters but no amount when the price changes then the amount is computed`() {
        // WHEN
        val result = draft.copy(litersText = "10").withPrice("1,5")

        // THEN
        assertEquals("15,00", result.amountText)
    }

    @Test
    fun `given a price when the liters change then the amount is computed`() {
        // WHEN
        val result = draft.copy(priceText = "1,5").withLiters("40")

        // THEN
        assertEquals("60,00", result.amountText)
    }

    @Test
    fun `given letters in the odometer when it changes then only the digits stay`() {
        // WHEN
        val result = draft.withOdometer("12a3 4km")

        // THEN
        assertEquals("1234", result.odometerText)
    }

    @Test
    fun `given price and liters when checking validity then the draft is valid`() {
        assertTrue(draft.copy(priceText = "1,5", litersText = "20").isValid)
    }

    @Test
    fun `given no liters when checking validity then the draft is invalid`() {
        assertFalse(draft.copy(priceText = "1,5").isValid)
    }

    @Test
    fun `given a zero price when checking validity then the draft is invalid`() {
        assertFalse(draft.copy(priceText = "0", litersText = "20").isValid)
    }

    @Test
    fun `given a valid draft when converting then the refuel carries the typed values and the given id and date`() {
        // GIVEN
        val valid = draft.copy(priceText = "1,5", litersText = "20", odometerText = "1500", full = false)

        // WHEN
        val result = valid.toRefuel(id = "abc", dateMs = 99L)

        // THEN
        assertEquals(
            Refuel("abc", 99L, FuelType.DIESEL_A, liters = 20.0, pricePerLiter = 1.5, odometerKm = 1500, full = false),
            result
        )
    }

    @Test
    fun `given no odometer when converting then the refuel has no odometer`() {
        val result = draft.copy(priceText = "1,5", litersText = "20").toRefuel("a", 1L)

        assertNotNull(result)
        assertNull(result.odometerKm)
    }

    @Test
    fun `given an invalid draft when converting then there is no refuel`() {
        assertNull(draft.toRefuel("a", 1L))
    }
}
