package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.error.AppError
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
    /** Price of the fuel selected in the filters. */
    val price: Double,
    /** null if there is no location or the station has no coordinates. */
    val distanceKm: Double?,
    /**
     * Closed at the time of calculation (according to its schedule); if the schedule is not understood, it is taken
     * as open.
     */
    val closed: Boolean = false,
    /** Typical refuel + fuel of the round-trip detour; null without distance. */
    val realCost: Double? = null,
    /**
     * Savings (positive) or extra cost (negative) against the reference; null if it does not reach the threshold.
     */
    val savings: Double? = null,
    /** The nearest open one: the savings of the others are computed against it. */
    val isReference: Boolean = false
)

data class ProvincialAverage(val average: Double, val samples: Int)

data class ExploreUiState(
    val loading: Boolean = false,
    /** Showing cache data while the new data is downloaded. */
    val updating: Boolean = false,
    val error: AppError? = null,
    val date: String = "",
    val filters: Filters = Filters(),
    val location: LocationState = LocationState.Unknown,
    val locationOutsideSpain: Boolean = false,
    val availableBrands: List<String> = emptyList(),
    val activeFilters: Int = 0,
    val results: List<StationItem> = emptyList(),
    /** 25th and 75th percentiles of the price among the results, to mark what is cheap and what is expensive. */
    val cheapPrice: Double? = null,
    /** Where the data comes from: "Avila", "Madrid y 3 mas", "toda Espana". */
    val scope: String? = null,
    val expensivePrice: Double? = null,
    /** Lowest price among the results (the one announced in the header; cheapPrice is a percentile). */
    val minPrice: Double? = null,
    val provincialAverages: Map<String, ProvincialAverage> = emptyMap(),
    /** Center chosen with "Search this area"; null = around the user. */
    val area: GeoCoordinate? = null
)
