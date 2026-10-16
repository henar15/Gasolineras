package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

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
        val estado = construirUiState(datos, Filtros(radioKm = 10), sol)
        assertEquals(listOf("media", "cerca-cara"), estado.resultados.map { it.gasolinera.id })
    }

    @Test
    fun ordenPorDistancia() {
        val estado = construirUiState(datos, Filtros(radioKm = null, orden = Orden.DISTANCIA), sol)
        assertEquals(listOf("cerca-cara", "media", "lejos-barata"), estado.resultados.map { it.gasolinera.id })
    }

    @Test
    fun sinUbicacionSeOrdenaPorPrecioYNoHayRadio() {
        val estado = construirUiState(datos, Filtros(orden = Orden.DISTANCIA), EstadoUbicacion.Denegada)
        assertEquals(listOf("lejos-barata", "media", "cerca-cara"), estado.resultados.map { it.gasolinera.id })
    }

    @Test
    fun distanciasDeOtraPosicionSeIgnoran() {
        val otra = EstadoUbicacion.Disponible(0.0, 0.0)
        val obsoletas = calcularDistancias(datos.gasolineras, otra)
        val estado = construirUiState(datos, Filtros(radioKm = 10), sol, obsoletas)
        assertEquals(2, estado.resultados.size)
    }

    @Test
    fun uiStateIncluyeMapaDeMediasProvincialesParaElCombustibleSeleccionado() {
        val g1 = gasolinera("1", 1.40, 0.01)
        val g2 = gasolinera("2", 1.60, 0.02)
        val estado = construirUiState(
            Datos(gasolineras = listOf(g1, g2)),
            Filtros(combustible = Combustible.GASOLINA_95_E5),
            EstadoUbicacion.Desconocida
        )
        val media28 = estado.mediasProvinciales["28"]
        assertNotNull(media28)
        assertEquals(1.50, media28.media, 0.001)
    }
}
