package com.example.gasolineras.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals

class MarcasTest {
    @Test
    fun reconocePlenoilYMarcasCompuestas() {
        assertEquals("PLENOIL", marcaDe("PLENOIL ALCORCON"))
        assertEquals("REPSOL", marcaDe("E.S. REPSOL - LA ELIPA"))
        assertEquals(MARCA_OTRAS, marcaDe("GASOLINERA PACO"))
    }
}
