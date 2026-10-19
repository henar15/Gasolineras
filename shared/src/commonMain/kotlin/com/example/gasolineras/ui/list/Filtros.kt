package com.example.gasolineras.ui.list

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Station
import com.example.gasolineras.domain.model.Vehicle
import com.example.gasolineras.domain.util.GeoCoordinate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

const val DEFAULT_RADIUS_KM = 10

@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class SortOrder(val label: String) {
    /** Coste real: repostaje tipico + desvio. Antes "Equilibrada", con otra formula. */
    @JsonNames("EQUILIBRADA")
    BEST("Mejor"),
    PRICE("Barata"),
    DISTANCE("Cerca")
}

data class Filters(
    val search: String = "",
    val fuel: FuelType = FuelType.GASOLINE_95_E5,
    val sortOrder: SortOrder = SortOrder.BEST,
    /** null = sin limite de distancia. Solo se aplica si hay ubicacion y no se esta buscando por texto. */
    val radiusKm: Int? = DEFAULT_RADIUS_KM,
    /** null = sin limite de precio. */
    val maxPrice: Double? = null,
    val only24h: Boolean = false,
    /** Vacio = todas las marcas. */
    val brands: Set<String> = emptySet(),
    /** Viene de Ajustes; no cuenta como filtro activo ni se borra al limpiar. */
    val vehicle: Vehicle = Vehicle()
)

sealed interface LocationState {
    data object Unknown : LocationState
    data object Requesting : LocationState
    data class Available(val latitude: Double, val longitude: Double) : LocationState
    data object Denied : LocationState
    data object Unavailable : LocationState
}

data class StationItem(
    val station: Station,
    /** Precio del combustible seleccionado en los filtros. */
    val price: Double,
    /** null si no hay ubicacion o la estacion no tiene coordenadas. */
    val distanceKm: Double?,
    /** Cerrada a la hora del calculo (segun su horario); si el horario no se entiende, se da por abierta. */
    val closed: Boolean = false,
    /** Repostaje tipico + combustible del desvio de ida y vuelta; null sin distancia. */
    val realCost: Double? = null,
    /** Ahorro (positivo) o sobrecoste (negativo) frente a la referencia; null si no llega al umbral. */
    val savings: Double? = null,
    /** La abierta mas cercana: contra ella se calcula el ahorro de las demas. */
    val isReference: Boolean = false
)

data class ProvincialAverage(val average: Double, val samples: Int)

data class ExploreUiState(
    val loading: Boolean = false,
    /** Mostrando datos de la cache mientras se descargan los nuevos. */
    val updating: Boolean = false,
    val error: String? = null,
    val date: String = "",
    val filters: Filters = Filters(),
    val location: LocationState = LocationState.Unknown,
    val locationOutsideSpain: Boolean = false,
    val availableBrands: List<String> = emptyList(),
    val activeFilters: Int = 0,
    val results: List<StationItem> = emptyList(),
    /** Percentiles 25 y 75 del precio entre los resultados, para marcar lo barato y lo caro. */
    val cheapPrice: Double? = null,
    /** De donde salen los datos: "Avila", "Madrid y 3 mas", "toda Espana". */
    val scope: String? = null,
    val expensivePrice: Double? = null,
    /** Precio más bajo entre los resultados (el que se anuncia en la cabecera; precioBarato es un percentil). */
    val minPrice: Double? = null,
    val provincialAverages: Map<String, ProvincialAverage> = emptyMap(),
    /** Centro elegido con "Buscar en esta zona"; null = alrededor del usuario. */
    val area: GeoCoordinate? = null
)
