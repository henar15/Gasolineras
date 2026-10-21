package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm

/** From this distance between the current center and the camera, "Search this area" is offered. */
const val NEW_AREA_THRESHOLD_KM = 2.0

/** Search center: the area chosen on the map or, if none, the user's location. */
fun effectiveCenter(location: LocationState, area: GeoCoordinate?): LocationState =
    area?.let { LocationState.Available(it.lat, it.lon) } ?: location

fun isNewArea(activeCenter: LocationState, camera: GeoCoordinate): Boolean {
    val center = activeCenter as? LocationState.Available ?: return true
    return distanceKm(center.latitude, center.longitude, camera.lat, camera.lon) > NEW_AREA_THRESHOLD_KM
}
