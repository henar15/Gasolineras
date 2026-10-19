package com.example.gasolineras.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals

class BrandsTest {
    @Test
    fun `given Plenoil and compound brands when recognizing then they are identified`() {
        assertEquals("PLENOIL", brandOf("PLENOIL ALCORCON"))
        assertEquals("REPSOL", brandOf("E.S. REPSOL - LA ELIPA"))
        assertEquals(BRAND_OTHERS, brandOf("GASOLINERA PACO"))
    }
}
