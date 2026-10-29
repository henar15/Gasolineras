package com.example.gasolineras.core.navigation

import androidx.navigation3.runtime.NavKey
import com.example.gasolineras.core.domain.FuelType
import kotlinx.serialization.Serializable

/** Every destination of the app. They are serializable so the back stack survives the system killing the process. */
@Serializable
sealed interface Route : NavKey {
    /** The map with the list of stations; the start of the app. */
    @Serializable
    data object Explore : Route

    /** The detail of a station, opened on [fuel] when the station sells it (null: the explored fuel). */
    @Serializable
    data class Detail(val stationId: String, val fuel: FuelType? = null) : Route

    /** Stations along a route, starting with [fuel] selected. */
    @Serializable
    data class RoutePlanner(val fuel: FuelType) : Route

    /** "Garage": the car profiles, the refuels summary and the LPG link. */
    @Serializable
    data object Garage : Route

    @Serializable
    data object Refuels : Route

    @Serializable
    data object Lpg : Route

    @Serializable
    data object Favorites : Route

    /**
     * The car editor. [profileId] null = a new car. With [startBifuel] the editor starts with LPG as a pending change.
     */
    @Serializable
    data class ProfileEditor(val profileId: String? = null, val startBifuel: Boolean = false) : Route
}
