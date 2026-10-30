package com.example.gasolineras.features.route.ui.components

import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.features.route.domain.RouteStretch

/** One line of the list of the route: a stretch heading, a station of it or a gap without stations. */
sealed interface RouteListEntry {
    val key: String

    data class Heading(val stretch: RouteStretch.Priced, override val key: String) : RouteListEntry

    data class Stop(val station: RouteStation, val level: PriceLevel) : RouteListEntry {
        override val key: String get() = stopKey(station.station.id)
    }

    data class Gap(val stretch: RouteStretch.NoStation, override val key: String) : RouteListEntry
}

fun stopKey(stationId: String): String = "stop-$stationId"

/** The stretches flattened into the lines of the list, in order. */
fun routeListEntries(stretches: List<RouteStretch>): List<RouteListEntry> =
    stretches.flatMapIndexed { i, stretch ->
        when (stretch) {
            is RouteStretch.Priced ->
                listOf(RouteListEntry.Heading(stretch, "stretch-$i")) +
                    stretch.stations.map { RouteListEntry.Stop(it, stretch.level) }
            is RouteStretch.NoStation -> listOf(RouteListEntry.Gap(stretch, "gap-$i"))
        }
    }
