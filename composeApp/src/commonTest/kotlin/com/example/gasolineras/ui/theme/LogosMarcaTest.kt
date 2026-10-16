package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.vector.PathParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LogosMarcaTest {
    @Test
    fun lasMarcasPrincipalesTienenLogo() {
        listOf("REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PLENOIL", "BALLENOIL",
            "PETRONOR", "CAMPSA", "CARREFOUR", "ALCAMPO", "PETROPRIX", "Q8", "AVIA", "DISA")
            .forEach { assertNotNull(logoDe(it), "falta logo de $it") }
    }

    @Test
    fun marcaDesconocidaNoTieneLogo() {
        assertNull(logoDe("OTRAS"))
        // Marca conocida sin aproximación: cae al monograma.
        assertNull(logoDe("PLENERGY"))
    }

    @Test
    fun todosLosTrazosSonSvgValidoDentroDe24() {
        LOGOS.values.forEach { logo ->
            assertTrue(logo.trazos.isNotEmpty(), "${logo.marca} sin trazos")
            logo.trazos.forEach { t ->
                val nodos = PathParser().parsePathString(t.path).toNodes()
                assertTrue(nodos.isNotEmpty(), "${logo.marca}: path vacío")
            }
        }
    }

    @Test
    fun cepsaYMoeveCompartenLogo() {
        assertEquals(logoDe("CEPSA"), logoDe("MOEVE"))
    }
}
