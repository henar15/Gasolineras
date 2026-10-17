package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConstruirUiStateTest {

    // Madrid, Puerta del Sol. 0,01 grados de latitud ~ 1,11 km.
    private val sol = EstadoUbicacion.Disponible(40.4168, -3.7038)

    private fun gasolinera(id: String, precio: Double, dLat: Double) = Gasolinera(
        id = id, rotulo = "G$id", marca = "OTRAS", direccion = "", codigoPostal = "28001", idProvincia = "28", idMunicipio = "4354", margen = "D",
        localidad = "Madrid", municipio = "Madrid", provincia = "Madrid", horario = "",
        latitud = sol.latitud + dLat, longitud = sol.longitud,
        precios = mapOf(Combustible.GASOLINA_95_E5 to precio)
    )

    private val datos = Datos(
        gasolineras = listOf(
            gasolinera("cerca-cara", 1.70, 0.01),   // ~1,1 km
            gasolinera("media", 1.60, 0.05),        // ~5,6 km
            gasolinera("lejos-barata", 1.50, 0.11)  // ~12,2 km
        )
    )

    @Test
    fun elRadioExcluyeLasMasLejanas() {
        val estado = construirUiState(datos, Filtros(radioKm = 10), sol, litrosTipicos = LITROS, ahora = AHORA)
        assertEquals(listOf("media", "cerca-cara"), estado.resultados.map { it.gasolinera.id })
    }

    @Test
    fun ordenPorDistancia() {
        val estado = construirUiState(datos, Filtros(radioKm = null, orden = Orden.DISTANCIA), sol, litrosTipicos = LITROS, ahora = AHORA)
        assertEquals(listOf("cerca-cara", "media", "lejos-barata"), estado.resultados.map { it.gasolinera.id })
    }

    @Test
    fun sinUbicacionSeOrdenaPorPrecioYNoHayRadio() {
        val estado = construirUiState(datos, Filtros(orden = Orden.DISTANCIA), EstadoUbicacion.Denegada, litrosTipicos = LITROS, ahora = AHORA)
        assertEquals(listOf("lejos-barata", "media", "cerca-cara"), estado.resultados.map { it.gasolinera.id })
    }

    @Test
    fun distanciasDeOtraPosicionSeIgnoran() {
        val otra = EstadoUbicacion.Disponible(0.0, 0.0)
        val obsoletas = calcularDistancias(datos.gasolineras, otra)
        val estado = construirUiState(datos, Filtros(radioKm = 10), sol, obsoletas, LITROS, AHORA)
        assertEquals(2, estado.resultados.size)
    }

    @Test
    fun precioMinimoEsElMenorDeLosResultados() {
        // precioBarato es el percentil 25 (para colorear); la cabecera necesita el mínimo real.
        val varias = Datos(
            gasolineras = listOf(
                gasolinera("a", 1.739, 0.01),
                gasolinera("b", 1.659, 0.02),
                gasolinera("c", 1.800, 0.03),
                gasolinera("d", 1.750, 0.04),
                gasolinera("e", 1.700, 0.05)
            )
        )
        val estado = construirUiState(varias, Filtros(radioKm = null), sol, litrosTipicos = LITROS, ahora = AHORA)
        assertEquals(1.659, estado.precioMinimo)
    }

    @Test
    fun sinResultadosNoHayPrecioMinimo() {
        val estado = construirUiState(Datos(gasolineras = emptyList()), Filtros(), sol, litrosTipicos = LITROS, ahora = AHORA)
        assertNull(estado.precioMinimo)
    }

    @Test
    fun uiStateIncluyeMapaDeMediasProvincialesParaElCombustibleSeleccionado() {
        val g1 = gasolinera("1", 1.40, 0.01)
        val g2 = gasolinera("2", 1.60, 0.02)
        val estado = construirUiState(
            Datos(gasolineras = listOf(g1, g2)),
            Filtros(combustible = Combustible.GASOLINA_95_E5),
            EstadoUbicacion.Desconocida,
            litrosTipicos = LITROS,
            ahora = AHORA
        )
        val media28 = estado.mediasProvinciales["28"]
        assertNotNull(media28)
        assertEquals(1.50, media28.media, 0.001)
    }

    // ------------------------------------------------ orden Mejor, referencia, ahorro y cerradas

    private data class Est(val g: Gasolinera, val km: Double?)

    /** [km] null = sin coordenadas. Las cerradas tienen un horario que a [AHORA] (martes 13:00) no abre. */
    private fun est(id: String, precio: Double, km: Double?, cerrada: Boolean = false) = Est(
        gasolineraDePrueba(
            id = id,
            horario = if (cerrada) "L-D: 06:00-07:00" else "L-D: 24H",
            latitud = if (km == null) null else sol.latitud,
            longitud = if (km == null) null else sol.longitud,
            precios = mapOf(Combustible.GASOLINA_95_E5 to precio)
        ),
        km
    )

    /** Con ubicacion y [Distancias] hechas a mano: la distancia de cada estacion es exactamente su km. */
    private fun construir(orden: Orden, estaciones: List<Est>): GasolinerasUiState {
        val d = Datos(gasolineras = estaciones.map { it.g })
        val dist = Distancias(sol, DoubleArray(estaciones.size) { estaciones[it].km ?: Double.NaN })
        return construirUiState(d, Filtros(orden = orden, radioKm = null), sol, dist, LITROS, AHORA)
    }

    private fun construirSinUbicacion(orden: Orden, estaciones: List<Est>): GasolinerasUiState =
        construirUiState(
            Datos(gasolineras = estaciones.map { it.g }),
            Filtros(orden = orden, radioKm = null),
            EstadoUbicacion.Denegada,
            litrosTipicos = LITROS,
            ahora = AHORA
        )

    @Test
    fun mejorPrefiereLaCercanaAUnaLejanaPorUnCentimo() {
        // A: 1,700 a 0,5 km; B: 1,690 a 9,8 km. Barata pone B primero; Mejor pone A.
        val s = construir(orden = Orden.MEJOR, estaciones = listOf(est("A", 1.700, 0.5), est("B", 1.690, 9.8)))
        assertEquals(listOf("A", "B"), s.resultados.map { it.gasolinera.id })
    }

    @Test
    fun lasCerradasVanAlFinalEnLosTresOrdenes() {
        Orden.entries.forEach { o ->
            val s = construir(orden = o, estaciones = listOf(est("C", 1.50, 0.2, cerrada = true), est("A", 1.70, 1.0), est("B", 1.80, 2.0)))
            assertEquals("C", s.resultados.last().gasolinera.id, "orden $o")
            assertTrue(s.resultados.last().cerrada, "orden $o")
        }
    }

    @Test
    fun laReferenciaEsLaAbiertaMasCercanaYTieneAhorroNulo() {
        val s = construir(orden = Orden.MEJOR, estaciones = listOf(est("C", 1.50, 0.2, cerrada = true), est("A", 1.70, 1.0), est("B", 1.60, 2.0)))
        val a = s.resultados.first { it.gasolinera.id == "A" }
        assertTrue(a.esReferencia); assertNull(a.ahorro)
        assertTrue((s.resultados.first { it.gasolinera.id == "B" }.ahorro ?: 0.0) > 0.0)
    }

    @Test
    fun sinUbicacionSeOrdenaPorPrecioYSinAhorro() {
        val s = construirSinUbicacion(orden = Orden.MEJOR, estaciones = listOf(est("A", 1.80, null), est("B", 1.60, null)))
        assertEquals(listOf("B", "A"), s.resultados.map { it.gasolinera.id })
        assertTrue(s.resultados.all { it.ahorro == null && !it.esReferencia })
    }

    private companion object {
        const val LITROS = 35.0
        /** Martes 13/10/2026 a las 13:00. */
        val AHORA = LocalDateTime(2026, 10, 13, 13, 0)
    }
}
