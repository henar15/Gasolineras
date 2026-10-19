package com.example.gasolineras.domain.model

import com.example.gasolineras.ui.list.Filtros
import com.example.gasolineras.ui.list.Orden
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerfilTest {
    private val golf = PerfilCoche(
        id = "a", nombre = "Golf", vehiculo = Vehiculo(litrosDeposito = 50),
        busqueda = PreferenciasBusqueda(Combustible.GASOLEO_A, Orden.PRECIO, 10, emptySet())
    )
    private val filtrosDelGolf = Filtros(combustible = Combustible.GASOLEO_A, orden = Orden.PRECIO, radioKm = 10)

    @Test
    fun filtrosIgualesAlPerfilNoEstanModificados() {
        assertFalse(estaModificado(golf, filtrosDelGolf))
    }

    @Test
    fun combustibleOrdenRadioYMarcasCuentanComoCambio() {
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(combustible = Combustible.GASOLINA_95_E5)))
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(orden = Orden.DISTANCIA)))
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(radioKm = null)))
        assertTrue(estaModificado(golf, filtrosDelGolf.copy(marcas = setOf("REPSOL"))))
    }

    @Test
    fun textoPrecioMaximoY24hNoCuentan() {
        assertFalse(estaModificado(golf, filtrosDelGolf.copy(busqueda = "toledo", precioMax = 1.7, solo24h = true)))
    }

    @Test
    fun preferenciasDeLosFiltrosActuales() {
        assertEquals(
            PreferenciasBusqueda(Combustible.GLP, Orden.DISTANCIA, null, setOf("REPSOL")),
            preferenciasDe(Filtros(combustible = Combustible.GLP, orden = Orden.DISTANCIA, radioKm = null, marcas = setOf("REPSOL")))
        )
    }

    @Test
    fun perfilInicialUsaElCocheGuardadoYSuCombustible() {
        val v = Vehiculo(litrosDeposito = 60, combustibleBase = Combustible.GASOLEO_A)
        val p = perfilInicial(v, id = "x")
        assertEquals("Mi coche", p.nombre)
        assertEquals(v, p.vehiculo)
        assertEquals(Combustible.GASOLEO_A, p.busqueda.combustible)
    }

    @Test
    fun vueltaAlPerfilSoloTrasCincoMinutos() {
        assertFalse(debeVolverAlPerfil(salidaMs = 0, ahoraMs = 4 * 60_000))
        assertTrue(debeVolverAlPerfil(salidaMs = 0, ahoraMs = 5 * 60_000))
        assertFalse(debeVolverAlPerfil(salidaMs = null, ahoraMs = 99 * 60_000)) // nunca salió
    }
}
