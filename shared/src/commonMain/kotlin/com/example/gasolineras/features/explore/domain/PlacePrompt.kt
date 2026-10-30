package com.example.gasolineras.features.explore.domain

import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.utils.GeoCoordinate

/** What Explore offers when there is nowhere to measure distances from. */
enum class PlacePrompt { NONE, DIALOG, CHIP }

/**
 * What the session remembers about the place picker. [offered]: it was already shown and closed (or a place was
 * picked), so it does not open on its own again. [reopened]: the user asked for it again from the chip.
 */
data class PickerMemory(val offered: Boolean = false, val reopened: Boolean = false)

/**
 * Without the user's location and without a chosen place, the picker opens once per session; after that a chip offers
 * it. While the location is still being resolved nothing is offered (it may yet arrive).
 */
fun placePrompt(location: LocationState, area: GeoCoordinate?, memory: PickerMemory): PlacePrompt = when {
    area != null || location is LocationState.Available -> PlacePrompt.NONE
    location is LocationState.Unknown || location is LocationState.Requesting -> PlacePrompt.NONE
    memory.reopened || !memory.offered -> PlacePrompt.DIALOG
    else -> PlacePrompt.CHIP
}

/** The first-load notice yields to the place dialog: both at once would paint one over the other. */
fun showInitialLoad(loading: Boolean, prompt: PlacePrompt): Boolean = loading && prompt != PlacePrompt.DIALOG
