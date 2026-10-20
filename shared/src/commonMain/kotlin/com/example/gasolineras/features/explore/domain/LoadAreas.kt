package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.provinceName
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.utils.titleFormat

/**
 * What to download. With location and radius: only the provinces that touch the circle. Text search, "All" radius or
 * no location: all Spain. While waiting for the location: null (not loaded yet).
 */
fun computeLoadArea(location: LocationState, radiusKm: Int?, search: String): LoadArea? = when {
    search.isNotBlank() -> LoadArea.All
    location is LocationState.Unknown || location is LocationState.Requesting -> null
    location is LocationState.Available && radiusKm != null ->
        provincesInRadius(location.latitude, location.longitude, radiusKm.toDouble())
            .takeIf { it.isNotEmpty() } // outside Spain it touches none: falls back to all
            ?.let { LoadArea.Provinces(it) } ?: LoadArea.All
    else -> LoadArea.All
}

/** Where the data on screen comes from, for the header: the whole country or the names of some provinces. */
sealed interface AreaDescription {
    data object WholeCountry : AreaDescription

    /** Province names, in alphabetical order. */
    data class Provinces(val names: List<String>) : AreaDescription
}

fun describeLoadArea(loadArea: LoadArea?): AreaDescription? = when (loadArea) {
    null -> null
    LoadArea.All -> AreaDescription.WholeCountry
    is LoadArea.Provinces -> loadArea.ids
        .mapNotNull { provinceName(it) }
        .map { it.titleFormat() }
        .sorted()
        .takeIf { it.isNotEmpty() }
        ?.let { AreaDescription.Provinces(it) }
}
