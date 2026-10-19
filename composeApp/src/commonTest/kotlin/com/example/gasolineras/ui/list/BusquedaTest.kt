package com.example.gasolineras.ui.list

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BusquedaTest {
    private fun item(id: String, rotulo: String, localidad: String, precio: Double, km: Double?) =
        ItemGasolinera(gasolineraDePrueba(id = id, rotulo = rotulo, localidad = localidad), precio, km)

    @Test
    fun marcasPorPrefijoSinTildesYMaximoDos() {
        val r = sugerenciasLocales("rep", emptyList(), listOf("REPSOL", "CEPSA", "REPSOL BUTANO", "BP"))
        assertEquals(listOf("REPSOL", "REPSOL BUTANO"), r.marcas)
    }

    @Test
    fun gasolinerasPorNombreOLocalidadOrdenadasPorDistancia() {
        val items = listOf(
            item("1", "BALLENOIL", "MADRID", 1.70, 5.0),
            item("2", "BALLENOIL", "GETAFE", 1.69, 2.0),
            item("3", "REPSOL", "ÁVILA", 1.80, 1.0)
        )
        assertEquals(listOf("2", "1"), sugerenciasLocales("ballen", items, emptyList()).gasolineras.map { it.gasolinera.id })
        assertEquals(listOf("3"), sugerenciasLocales("avila", items, emptyList()).gasolineras.map { it.gasolinera.id })
    }

    @Test
    fun textoCortoNoSugiereNada() {
        assertTrue(sugerenciasLocales("r", emptyList(), listOf("REPSOL")).vacia)
    }

    @Test
    fun otrasNoSeOfreceComoMarca() {
        assertTrue(sugerenciasLocales("otr", emptyList(), listOf("OTRAS")).marcas.isEmpty())
    }

    @Test
    fun laBusquedaPrincipalIgnoraTildes() {
        // Sin esto, "avila" vaciaba los resultados antes de llegar a las sugerencias.
        val g = gasolineraDePrueba(localidad = "ÁVILA", provincia = "ÁVILA")
        assertTrue(g.coincide("avila"))
        assertTrue(gasolineraDePrueba(localidad = "LOGROÑO").coincide("logrono"))
    }
}
