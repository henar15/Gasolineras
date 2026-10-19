package com.example.gasolineras.ui.theme

import androidx.compose.ui.graphics.vector.PathParser
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LogosMarcaTest {
    private val principales = listOf(
        "REPSOL", "CEPSA", "MOEVE", "BP", "SHELL", "GALP", "PLENOIL", "BALLENOIL",
        "PETRONOR", "CAMPSA", "CARREFOUR", "ALCAMPO", "PETROPRIX", "Q8", "AVIA", "DISA"
    )

    @Test
    fun lasMarcasPrincipalesTienenRecursoOTrazos() {
        principales.forEach { marca ->
            val logo = assertNotNull(logoDe(marca), "falta logo de $marca")
            assertTrue(logo.recurso != null || logo.trazos.isNotEmpty(), "$marca sin recurso ni trazos")
        }
    }

    @Test
    fun marcaDesconocidaNoTieneLogo() {
        assertNull(logoDe("OTRAS"))
        assertNull(logoDe(""))
    }

    @Test
    fun losRecursosOficialesTienenRutaDeArchivo() {
        LOGOS.values.filter { it.recurso != null }.forEach { logo ->
            val archivo = assertNotNull(logo.archivo, "${logo.marca} sin archivo")
            assertTrue(archivo.matches(Regex("drawable/logo_[a-z0-9_]+[.]png")), "${logo.marca}: $archivo")
        }
    }

    @Test
    fun losTrazosDeRespaldoSonSvgValido() {
        LOGOS.values.forEach { logo ->
            assertTrue(logo.recurso != null || logo.trazos.isNotEmpty(), "${logo.marca} vacío")
            logo.trazos.forEach { t ->
                val nodos = PathParser().parsePathString(t.path).toNodes()
                assertTrue(nodos.isNotEmpty(), "${logo.marca}: path vacío")
            }
        }
    }

    @Test
    fun moeveTieneLogoPropioDistintoDeCepsa() {
        val cepsa = assertNotNull(logoDe("CEPSA"))
        val moeve = assertNotNull(logoDe("MOEVE"))
        assertNotNull(moeve.recurso)
        assertNotEquals(cepsa.recurso, moeve.recurso)
    }
}
