package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import com.example.gasolineras.core.domain.LocationState

/** From this distance between the current center and the camera, "Search this area" is offered. */
internal const val NEW_AREA_THRESHOLD_KM = 2.0

/** Search center: the area chosen on the map or, if none, the user's location. */
internal fun effectiveCenter(u: LocationState, area: GeoCoordinate?): LocationState =
    area?.let { LocationState.Available(it.lat, it.lon) } ?: u

internal fun isNewArea(activeCenter: LocationState, camera: GeoCoordinate): Boolean {
    val c = activeCenter as? LocationState.Available ?: return true
    return distanceKm(c.latitude, c.longitude, camera.lat, camera.lon) > NEW_AREA_THRESHOLD_KM
}
