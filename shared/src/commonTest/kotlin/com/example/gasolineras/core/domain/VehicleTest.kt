package com.example.gasolineras.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VehicleTest {

    @Test
    fun `given a 12 L per 100 km car that burns 35 percent more on LPG when checking the LPG range then it fits`() {
        // GIVEN
        val lpgConsumption = 12.0 * 1.35

        // WHEN
        val range = Vehicle.LPG_CONSUMPTION_RANGE

        // THEN
        assertTrue(lpgConsumption in range)
        assertEquals(4.0..20.0, range)
    }
}
