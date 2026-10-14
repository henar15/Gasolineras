package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RutaTest {

    private fun gasolinera(id: String, lat: Double, lon: Double, glp: Double? = 0.9) = Gasolinera(
        id = id, rotulo = "G$id", marca = "", direccion = "", codigoPostal = "", localidad = "",
        municipio = "", provincia = "", idProvincia = "05", idMunicipio = "", margen = "", horario = "",
        latitud = lat, longitud = lon,
        precios = buildMap {
            put(Combustible.GASOLINA_95_E5, 1.5)
            if (glp != null) put(Combustible.GLP, glp)
        }
    )

    @Test
    fun decodificaLaPolilineaDeEjemploDeGoogle() {
        val puntos = decodificarPolilinea("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, puntos.size)
        assertEquals(38.5, puntos[0].lat, 1e-5)
        assertEquals(-120.2, puntos[0].lon, 1e-5)
        assertEquals(40.7, puntos[1].lat, 1e-5)
        assertEquals(-126.453, puntos[2].lon, 1e-5)
    }

    /** Ruta recta hacia el norte por el meridiano -4: ~111 km por grado. */
    private val recta = RutaGeo((0..10).map { PuntoGeo(40.0 + it * 0.1, -4.0) })

    @Test
    fun proyectaElKmYElDesvio() {
        assertEquals(111.2, recta.kmTotal, 0.5)
        // A medio camino y ~1 km al este.
        val p = recta.proyectar(40.5, -4.0 + 1.0 / (111.32 * kotlin.math.cos(40.5 * kotlin.math.PI / 180)), 3.0)!!
        assertEquals(55.6, p.kmRuta, 0.5)
        assertEquals(1.0, p.desvioKm, 0.05)
        assertNull(recta.proyectar(40.5, -3.9, 3.0)) // ~8,5 km
    }

    @Test
    fun estacionesEnRutaFiltraPorCombustibleYOrdenaPorKm() {
        val lista = listOf(
            gasolinera("lejos", 40.5, -3.8),
            gasolinera("norte", 40.9, -4.001),
            gasolinera("sur", 40.1, -3.999),
            gasolinera("singlp", 40.3, -4.0, glp = null)
        )
        val enRuta = estacionesEnRuta(recta, lista, Combustible.GLP, 2.0)
        assertEquals(listOf("sur", "norte"), enRuta.map { it.gasolinera.id })
    }

    @Test
    fun tramosIncluyenSalidaYDestino() {
        val enRuta = estacionesEnRuta(
            recta,
            listOf(gasolinera("a", 40.1, -4.0), gasolinera("b", 40.8, -4.0)),
            Combustible.GLP,
            2.0
        )
        val tramos = tramosSinEstacion(enRuta, recta.kmTotal)
        assertEquals(3, tramos.size)
        assertNull(tramos.first().desde)
        assertNull(tramos.last().hasta)
        assertEquals(77.9, tramos[1].km, 0.5)
        assertEquals(recta.kmTotal, tramos.sumOf { it.km }, 1e-6)
    }

    @Test
    fun sinEstacionesUnSoloTramo() {
        val tramos = tramosSinEstacion(emptyList(), 300.0)
        assertEquals(1, tramos.size)
        assertEquals(300.0, tramos.single().km)
    }

    @Test
    fun provinciasEnRutaCubreElRecorrido() {
        // Avila (05) -> Segovia (40) -> Valladolid (47) aprox.
        val ruta = RutaGeo(listOf(PuntoGeo(40.65, -4.70), PuntoGeo(40.95, -4.12), PuntoGeo(41.65, -4.72)))
        val ids = provinciasEnRuta(ruta, 2.0)
        assertTrue(ids.containsAll(setOf("05", "40", "47")))
    }
}
