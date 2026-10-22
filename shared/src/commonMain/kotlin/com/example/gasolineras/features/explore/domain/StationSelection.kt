package com.example.gasolineras.features.explore.domain

/**
 * The one station the user has chosen on Explore, whatever the window size. A pin marks it (card in the sheet) and a list
 * row or a link opens its detail; how that is painted (detail in the sheet, or in the right pane of two panes) is decided
 * by the navigation layer, not here. Rotating or resizing the window therefore keeps it.
 *
 * Invariant: [detailOpen] implies [id] is not null; the transitions below keep it.
 *
 * @param id the selected station, null if none.
 * @param detailOpen the user asked for the full detail (a list row or a link), not only the pin card.
 */
data class StationSelection(val id: String? = null, val detailOpen: Boolean = false) {

    /** A pin: the station is marked and any open detail closes. */
    fun selected(id: String) = StationSelection(id, detailOpen = false)

    /** A list row or a link to another station: the station is marked and its detail opens. */
    fun detailOpened(id: String) = StationSelection(id, detailOpen = true)

    /** The detail closes; the station stays marked. */
    fun detailClosed() = copy(detailOpen = false)

    fun cleared() = StationSelection()
}
