package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.utils.GeoCoordinate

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
