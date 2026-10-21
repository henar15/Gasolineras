package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.StateFlow

/** Where the user is. The platform reads the position; this keeps the last answer for every screen that needs it. */
interface LocationRepository {
    val state: StateFlow<LocationState>

    /** The position is being asked for. A position already known is kept while the new one arrives. */
    fun onRequested()

    /** May be called twice per request: last known position and then the fresh one. */
    fun onResult(result: LocationResult)
}
