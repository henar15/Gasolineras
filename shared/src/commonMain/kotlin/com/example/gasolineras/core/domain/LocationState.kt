package com.example.gasolineras.core.domain

/** Where the user is: asked for, known, denied or not available. */
sealed interface LocationState {
    data object Unknown : LocationState
    data object Requesting : LocationState
    data class Available(val latitude: Double, val longitude: Double) : LocationState
    data object Denied : LocationState
    data object Unavailable : LocationState
}
