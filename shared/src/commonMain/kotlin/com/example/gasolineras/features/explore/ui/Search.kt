package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.BRAND_OTHERS
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.utils.withoutAccents
import com.example.gasolineras.core.domain.StationItem

/** What is offered while typing in the search field. */
data class Suggestions(
    val brands: List<String> = emptyList(),
    val stations: List<StationItem> = emptyList(),
    val places: List<Place> = emptyList(),
    val searchingPlaces: Boolean = false
) {
    val emptyState: Boolean get() = brands.isEmpty() && stations.isEmpty() && places.isEmpty() && !searchingPlaces
}

internal const val MIN_SUGGESTION_CHARS = 2
/** Photon with two letters returns noise: it waits for the third. */
internal const val MIN_PLACE_CHARS = 3

/** Brands by prefix and stations by label, address or locality (no accents or uppercase). */
internal fun localSuggestions(text: String, items: List<StationItem>, brands: List<String>): Suggestions {
    val q = withoutAccents(text.trim())
    if (q.length < MIN_SUGGESTION_CHARS) return Suggestions()
    // "Otras" is not a brand anyone searches for by name.
    val m = brands.filter { it != BRAND_OTHERS && withoutAccents(it).startsWith(q) }.take(2)
    val g = items.asSequence()
        .filter {
            val x = it.station
            withoutAccents(x.brandLabel).contains(q) || withoutAccents(x.locality).contains(q) || withoutAccents(x.address).contains(q)
        }
        .sortedWith(compareBy<StationItem>({ it.distanceKm ?: Double.MAX_VALUE }, { it.price }))
        .take(4)
        .toList()
    return Suggestions(brands = m, stations = g)
}
