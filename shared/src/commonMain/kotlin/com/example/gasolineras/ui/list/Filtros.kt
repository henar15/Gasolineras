package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.PuntoGeo
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

const val RADIO_POR_DEFECTO_KM = 10

@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class Orden(val etiqueta: String) {
    /** Coste real: repostaje tipico + desvio. Antes "Equilibrada", con otra formula. */
    @JsonNames("EQUILIBRADA")
    MEJOR("Mejor"),
    PRECIO("Barata"),
    DISTANCIA("Cerca")
}

data class Filtros(
    val busqueda: String = "",
    val combustible: Combustible = Combustible.GASOLINA_95_E5,
    val orden: Orden = Orden.MEJOR,
    /** null = sin limite de distancia. Solo se aplica si hay ubicacion y no se esta buscando por texto. */
    val radioKm: Int? = RADIO_POR_DEFECTO_KM,
    /** null = sin limite de precio. */
    val precioMax: Double? = null,
    val solo24h: Boolean = false,
    /** Vacio = todas las marcas. */
    val marcas: Set<String> = emptySet(),
    /** Viene de Ajustes; no cuenta como filtro activo ni se borra al limpiar. */
    val vehiculo: Vehiculo = Vehiculo()
)

sealed interface EstadoUbicacion {
    data object Desconocida : EstadoUbicacion
    data object Solicitando : EstadoUbicacion
    data class Disponible(val latitud: Double, val longitud: Double) : EstadoUbicacion
    data object Denegada : EstadoUbicacion
    data object NoDisponible : EstadoUbicacion
}

data class ItemGasolinera(
    val gasolinera: Gasolinera,
    /** Precio del combustible seleccionado en los filtros. */
    val precio: Double,
    /** null si no hay ubicacion o la estacion no tiene coordenadas. */
    val distanciaKm: Double?,
    /** Cerrada a la hora del calculo (segun su horario); si el horario no se entiende, se da por abierta. */
    val cerrada: Boolean = false,
    /** Repostaje tipico + combustible del desvio de ida y vuelta; null sin distancia. */
    val costeReal: Double? = null,
    /** Ahorro (positivo) o sobrecoste (negativo) frente a la referencia; null si no llega al umbral. */
    val ahorro: Double? = null,
    /** La abierta mas cercana: contra ella se calcula el ahorro de las demas. */
    val esReferencia: Boolean = false
)

data class MediaProvincial(val media: Double, val muestras: Int)

data class GasolinerasUiState(
    val cargando: Boolean = false,
    /** Mostrando datos de la cache mientras se descargan los nuevos. */
    val actualizando: Boolean = false,
    val error: String? = null,
    val fecha: String = "",
    val filtros: Filtros = Filtros(),
    val ubicacion: EstadoUbicacion = EstadoUbicacion.Desconocida,
    val ubicacionFueraDeEspana: Boolean = false,
    val marcasDisponibles: List<String> = emptyList(),
    val filtrosActivos: Int = 0,
    val resultados: List<ItemGasolinera> = emptyList(),
    /** Percentiles 25 y 75 del precio entre los resultados, para marcar lo barato y lo caro. */
    val precioBarato: Double? = null,
    /** De donde salen los datos: "Avila", "Madrid y 3 mas", "toda Espana". */
    val ambito: String? = null,
    val precioCaro: Double? = null,
    /** Precio más bajo entre los resultados (el que se anuncia en la cabecera; precioBarato es un percentil). */
    val precioMinimo: Double? = null,
    val mediasProvinciales: Map<String, MediaProvincial> = emptyMap(),
    /** Centro elegido con "Buscar en esta zona"; null = alrededor del usuario. */
    val zona: PuntoGeo? = null
)
