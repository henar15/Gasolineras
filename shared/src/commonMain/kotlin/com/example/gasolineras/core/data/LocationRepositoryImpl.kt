package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.LocationRepository
import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.utils.distanceKm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** If a new GPS reading is closer than this to the previous one, the position does not change (no re-sorting). */
private const val MOVEMENT_THRESHOLD_KM = 0.3

class LocationRepositoryImpl : LocationRepository {
    private val current = MutableStateFlow<LocationState>(LocationState.Unknown)

    override val state: StateFlow<LocationState> = current.asStateFlow()

    override fun onRequested() {
        current.update { if (it is LocationState.Available) it else LocationState.Requesting }
    }

    override fun onResult(result: LocationResult) {
        current.update { previous ->
            val known = previous as? LocationState.Available
            when (result) {
                is LocationResult.Ok -> if (known != null && isNear(known, result)) known else toState(result)
                LocationResult.PermissionDenied -> LocationState.Denied
                // A failed fresh reading does not erase a position we already have.
                LocationResult.Unavailable -> known ?: LocationState.Unavailable
            }
        }
    }

    private fun isNear(known: LocationState.Available, result: LocationResult.Ok): Boolean =
        distanceKm(known.latitude, known.longitude, result.latitude, result.longitude) < MOVEMENT_THRESHOLD_KM

    private fun toState(result: LocationResult.Ok) = LocationState.Available(result.latitude, result.longitude)
}
