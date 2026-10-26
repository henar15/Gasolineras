package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.utils.GeoCoordinate

/**
 * Whether the location button is offered. With a map it always is (it moves the camera or asks for the location).
 * Without one it only shows when it changes the list: back from a chosen area to the user's own location. Centering
 * does nothing without a map, asking again after a browser denial returns at once, and without location the chip
 * "Sin ubicación, elegir sitio" is the way in. Hidden as well while the detail fills the panel (it would float over it).
 */
internal fun recenterShown(
    showMap: Boolean,
    location: LocationState,
    area: GeoCoordinate?,
    detailFillsPanel: Boolean
): Boolean = showMap || (!detailFillsPanel && location is LocationState.Available && area != null)
