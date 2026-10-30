package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LpgVersusBaseTest {

    private val bifuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5)

    @Test
    fun `given a bifuel and a station with LPG and its gasoline when comparing then LPG is cheaper by the difference`() {
        // GIVEN
        val prices = mapOf(FuelType.LPG to 0.899, FuelType.GASOLINE_95_E5 to 1.579, FuelType.DIESEL_A to 1.499)

        // WHEN
        val versus = lpgVersusBase(prices, bifuel)

        // THEN: 0.68 EUR/L less, 43 % of the gasoline price
        assertEquals(LpgVersusBase(base = FuelType.GASOLINE_95_E5, cheaperBy = 0.68, percent = 43), versus)
    }

    @Test
    fun `given a bifuel on 98 when comparing then it compares with the 98 of the station`() {
        // GIVEN
        val prices = mapOf(FuelType.LPG to 0.9, FuelType.GASOLINE_95_E5 to 1.5, FuelType.GASOLINE_98_E5 to 1.8)

        // WHEN
        val versus = lpgVersusBase(prices, bifuel.copy(baseFuel = FuelType.GASOLINE_98_E5))

        // THEN
        assertEquals(LpgVersusBase(base = FuelType.GASOLINE_98_E5, cheaperBy = 0.9, percent = 50), versus)
    }

    @Test
    fun `given a station without LPG when comparing then there is nothing to say`() {
        assertNull(lpgVersusBase(mapOf(FuelType.GASOLINE_95_E5 to 1.5), bifuel))
    }

    @Test
    fun `given a station without the base gasoline when comparing then there is nothing to say`() {
        assertNull(lpgVersusBase(mapOf(FuelType.LPG to 0.9, FuelType.DIESEL_A to 1.4), bifuel))
    }

    @Test
    fun `given a car without LPG when comparing then there is nothing to say`() {
        val prices = mapOf(FuelType.LPG to 0.9, FuelType.GASOLINE_95_E5 to 1.5)

        assertNull(lpgVersusBase(prices, Vehicle()))
    }
}
