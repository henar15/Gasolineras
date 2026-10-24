package com.example.gasolineras.core.platform

import com.example.gasolineras.core.domain.LocationResult

/** Codes of the W3C Geolocation API (`GeolocationPositionError.code`). */
const val GEOLOCATION_PERMISSION_DENIED = 1
const val GEOLOCATION_POSITION_UNAVAILABLE = 2
const val GEOLOCATION_TIMEOUT = 3

/** What a failed browser geolocation means for the [LocationService] contract. */
fun geolocationFailure(code: Int): LocationResult =
    if (code == GEOLOCATION_PERMISSION_DENIED) LocationResult.PermissionDenied else LocationResult.Unavailable
