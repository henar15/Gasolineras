package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * What the user is exploring right now, for the screens that look at a station from it (the detail compares its price
 * with the list around it).
 */
data class ExplorationSnapshot(
    val fuel: FuelType = FuelType.GASOLINE_95_E5,
    val tankLiters: Int = Vehicle().tankLiters,
    val location: LocationState = LocationState.Unknown,
    val date: String = "",
    /** The list as filtered and sorted for [fuel]. The detail does not read it: it compares with [stations]. */
    val results: List<StationItem> = emptyList(),
    val provincialAverages: Map<String, ProvincialAverage> = emptyMap(),
    /** Every station of the loaded area, with or without the fuel. */
    val stations: List<Station> = emptyList()
)

/** The exploration in progress: Explore publishes it, the detail reads it. */
interface ExplorationRepository {
    val snapshot: StateFlow<ExplorationSnapshot>

    fun publish(snapshot: ExplorationSnapshot)
}
