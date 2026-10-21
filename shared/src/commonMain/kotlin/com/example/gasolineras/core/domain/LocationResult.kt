package com.example.gasolineras.core.domain

/** What the platform answers when the position is asked for. */
sealed interface LocationResult {
    data class Ok(val latitude: Double, val longitude: Double) : LocationResult
    data object PermissionDenied : LocationResult
    data object Unavailable : LocationResult
}
