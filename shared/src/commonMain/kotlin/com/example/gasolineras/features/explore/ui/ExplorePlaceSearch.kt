package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.explore.domain.MIN_PLACE_CHARS
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

/** Wait before asking Photon: public server, not one request per keystroke. */
private const val PLACES_WAIT_MS = 350L
private const val MAX_PLACES = 5

internal data class SearchedPlaces(val places: List<Place> = emptyList(), val searching: Boolean = false)

/**
 * Photon places for the text in [query]. Emits immediately (with [SearchedPlaces.searching]) so that combines
 * do not hold back the rest; each keystroke cancels the previous search.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun photonPlacesFlow(
    query: Flow<String>,
    planner: RoutePlanner,
    currentCenter: () -> LocationState.Available?
): Flow<SearchedPlaces> =
    query.map { it.trim() }.distinctUntilChanged().transformLatest { q ->
        if (q.length < MIN_PLACE_CHARS) {
            emit(SearchedPlaces())
            return@transformLatest
        }
        emit(SearchedPlaces(searching = true))
        delay(PLACES_WAIT_MS)
        val activeCenter = currentCenter()
        // No network or Photon down: the section stays empty, without notice (the user did not ask for it).
        val found = runSuspendCatching {
            planner.searchPlaces(q, activeCenter?.let { GeoCoordinate(it.latitude, it.longitude) })
        }.getOrDefault(emptyList())
        emit(SearchedPlaces(found.take(MAX_PLACES)))
    }
