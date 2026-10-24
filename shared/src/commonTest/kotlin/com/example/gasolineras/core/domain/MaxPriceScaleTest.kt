package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MaxPriceScaleTest {

    @Test
    fun `given a gasoline when asking its scale then it is today's 1,00 to 2,50 in 29 steps`() {
        // WHEN
        val scale = FuelType.GASOLINE_95_E5.maxPriceScale

        // THEN
        assertEquals(MaxPriceScale(min = 1.0, max = 2.5, step = 0.05), scale)
        assertEquals(29, scale.steps)
    }

    @Test
    fun `given LPG when asking its scale then it starts at 0,50 so the cheap stations fit`() {
        // WHEN
        val scale = FuelType.LPG.maxPriceScale

        // THEN: LPG goes from 0,78 to 1,29 EUR/L
        assertEquals(MaxPriceScale(min = 0.5, max = 1.5, step = 0.05), scale)
        assertEquals(19, scale.steps)
    }

    @Test
    fun `given AdBlue when asking its scale then it is the LPG one`() {
        assertEquals(FuelType.LPG.maxPriceScale, FuelType.ADBLUE.maxPriceScale)
    }

    @Test
    fun `given natural gas or biogas when asking its scale then it is 1,00 to 3,00 per kilo`() {
        // GIVEN
        val gases = listOf(FuelType.CNG, FuelType.LNG, FuelType.BIOGAS_CNG, FuelType.BIOGAS_LNG)

        // WHEN
        val scales = gases.map { it.maxPriceScale }.toSet()

        // THEN: CNG averages 1,954 and LNG 1,826 EUR/kg
        assertEquals(setOf(MaxPriceScale(min = 1.0, max = 3.0, step = 0.05)), scales)
        assertEquals(39, scales.single().steps)
    }

    @Test
    fun `given hydrogen when asking its scale then both known prices fit below the top`() {
        // WHEN
        val scale = FuelType.HYDROGEN.maxPriceScale

        // THEN: the two stations sell at 9,90 and 25,00 EUR/kg
        assertEquals(MaxPriceScale(min = 5.0, max = 30.0, step = 0.5), scale)
        assertEquals(49, scale.steps)
        assertEquals(9.9, scale.limitAt(9.9))
        assertEquals(25.0, scale.limitAt(25.0))
    }

    @Test
    fun `given a slider position when reading the limit then the top is no limit and the rest is rounded to cents`() {
        // GIVEN
        val scale = FuelType.GASOLINE_95_E5.maxPriceScale

        // WHEN / THEN
        assertNull(scale.limitAt(2.5))
        assertNull(scale.limitAt(2.4999))
        assertEquals(1.23, scale.limitAt(1.234))
        assertEquals(1.05, scale.limitAt(1.05f.toDouble()))
    }

    @Test
    fun `given a maximum price that does not fit the new fuel when changing fuel then it is dropped`() {
        // GIVEN
        val gasoline = Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = 1.2)
        val lpg = Filters(fuel = FuelType.LPG, maxPrice = 0.8)

        // WHEN
        val hydrogen = gasoline.withFuel(FuelType.HYDROGEN)
        val backToGasoline = lpg.withFuel(FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(Filters(fuel = FuelType.HYDROGEN, maxPrice = null), hydrogen)
        assertEquals(Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = null), backToGasoline)
    }

    @Test
    fun `given a gasoline maximum price when changing to natural gas then it is dropped although it fits the scale`() {
        // GIVEN: 1,60 EUR/L would be read as 1,60 EUR/kg
        val gasoline = Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = 1.6)

        // WHEN
        val cng = gasoline.withFuel(FuelType.CNG)

        // THEN
        assertEquals(Filters(fuel = FuelType.CNG, maxPrice = null), cng)
    }

    @Test
    fun `given a maximum price and a fuel with the same scale when changing fuel then it is kept`() {
        // GIVEN
        val e5 = Filters(fuel = FuelType.GASOLINE_95_E5, maxPrice = 1.6, only24h = true)

        // WHEN
        val e98 = e5.withFuel(FuelType.GASOLINE_98_E5)

        // THEN
        assertEquals(e5.copy(fuel = FuelType.GASOLINE_98_E5), e98)
    }

    @Test
    fun `given no maximum price when changing fuel then there is still none`() {
        assertEquals(Filters(fuel = FuelType.CNG), Filters().withFuel(FuelType.CNG))
    }
}
