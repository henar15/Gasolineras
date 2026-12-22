package com.example.gasolineras.core.domain

data class StationItem(
    val station: Station,
    /** Price of the fuel selected in the filters. */
    val price: Double,
    /** null if there is no location or the station has no coordinates. */
    val distanceKm: Double?,
    /**
     * Closed at the time of calculation (according to its schedule); if the schedule is not understood, it is taken
     * as open.
     */
    val closed: Boolean = false,
    /** Parsed opening status from the schedule cache so list cards do not re-parse during composition. */
    val openingStatus: OpeningStatus? = null,
    /** True when [openingStatus] was computed (even if null) so cards skip re-parsing unparseable schedules. */
    val openingStatusParsed: Boolean = false,
    /** Typical refuel + fuel of the round-trip detour; null without distance. */
    val realCost: Double? = null,
    /**
     * Savings (positive) or extra cost (negative) against the reference; null if it does not reach the threshold.
     */
    val savings: Double? = null,
    /** The nearest open one: the savings of the others are computed against it. */
    val isReference: Boolean = false
)

data class ProvincialAverage(val average: Double, val samples: Int)
