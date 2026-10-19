package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm

/** A partir de esta distancia entre el centro actual y la cámara se ofrece "Buscar en esta zona". */
internal const val NEW_AREA_THRESHOLD_KM = 2.0

/** Centro de la búsqueda: la zona elegida en el mapa o, si no hay, la ubicación del usuario. */
internal fun effectiveCenter(u: LocationState, area: GeoCoordinate?): LocationState =
    area?.let { LocationState.Available(it.lat, it.lon) } ?: u

internal fun isNewArea(activeCenter: LocationState, camera: GeoCoordinate): Boolean {
    val c = activeCenter as? LocationState.Available ?: return true
    return distanceKm(c.latitude, c.longitude, camera.lat, camera.lon) > NEW_AREA_THRESHOLD_KM
}
