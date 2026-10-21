package com.example.gasolineras.core.theme

import androidx.compose.ui.graphics.vector.PathParser
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BrandLogosTest {
    private val primaryOnes = listOf(
        "REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PLENOIL", "BALLENOIL",
        "PETRONOR", "CAMPSA", "CARREFOUR", "ALCAMPO", "PETROPRIX", "Q8", "AVIA", "DISA"
    )

    @Test
    fun `given the main brands when looking up logos then they have a resource or strokes`() {
        primaryOnes.forEach { brand ->
            val logo = assertNotNull(logoOf(brand), "falta logo de $brand")
            assertTrue(logo.resource != null || logo.strokes.isNotEmpty(), "$brand sin recurso ni trazos")
        }
    }

    @Test
    fun `given an unknown brand when looking up its logo then there is none`() {
        assertNull(logoOf("OTRAS"))
        assertNull(logoOf(""))
    }

    @Test
    fun `given official resources when looking up then they have a file path`() {
        LOGOS.values.filter { it.resource != null }.forEach { logo ->
            val file = assertNotNull(logo.file, "${logo.brand} sin archivo")
            assertTrue(file.matches(Regex("drawable/logo_[a-z0-9_]+[.]png")), "${logo.brand}: $file")
        }
    }

    @Test
    fun `given fallback strokes when parsing then they are valid SVG`() {
        LOGOS.values.forEach { logo ->
            assertTrue(logo.resource != null || logo.strokes.isNotEmpty(), "${logo.brand} vacío")
            logo.strokes.forEach { t ->
                val nodes = PathParser().parsePathString(t.path).toNodes()
                assertTrue(nodes.isNotEmpty(), "${logo.brand}: path vacío")
            }
        }
    }

    @Test
    fun `given Moeve when looking up its logo then it differs from Cepsa`() {
        val cepsa = assertNotNull(logoOf("CEPSA"))
        val moeve = assertNotNull(logoOf("MOEVE"))
        assertNotNull(moeve.resource)
        assertNotEquals(cepsa.resource, moeve.resource)
    }
}
