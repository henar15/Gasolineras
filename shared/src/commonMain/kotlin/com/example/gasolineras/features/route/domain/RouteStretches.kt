package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.PriceBands
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.priceLevel

/** A leg longer than this without a station of the fuel is a stretch of its own ("no LPG for 162 km"). */
const val GAP_MIN_KM = 30.0

/** A piece of the route, from [fromKm] to [toKm]: the list of the route is drawn as these, one after the other. */
sealed interface RouteStretch {
    val fromKm: Double
    val toKm: Double

    /** Consecutive stations of the same price level; [fromPrice] is the cheapest of them. */
    data class Priced(
        override val fromKm: Double,
        override val toKm: Double,
        val level: PriceLevel,
        val stations: List<RouteStation>,
        val fromPrice: Double
    ) : RouteStretch

    /** More than [GAP_MIN_KM] without a station of the fuel. */
    data class NoStation(override val fromKm: Double, override val toKm: Double) : RouteStretch {
        val km: Double get() = toKm - fromKm
    }
}

/**
 * Splits the route into stretches: a new one starts when the price level changes, and the limit falls halfway between
 * the last station of one and the first of the next. A leg of more than [GAP_MIN_KM] without stations (also at the
 * start or at the end) is a [RouteStretch.NoStation] and the stations around it keep their own stretches.
 */
fun routeStretches(stations: List<RouteStation>, totalKm: Double, bands: PriceBands): List<RouteStretch> {
    val sorted = stations.sortedBy { it.routeKm }
    if (sorted.isEmpty()) return listOf(RouteStretch.NoStation(0.0, totalKm))
    val groups = groupsOf(sorted, bands)
    val result = ArrayList<RouteStretch>()
    val firstKm = sorted.first().routeKm
    if (firstKm > GAP_MIN_KM) result.add(RouteStretch.NoStation(0.0, firstKm))
    var start = if (firstKm > GAP_MIN_KM) firstKm else 0.0
    groups.forEachIndexed { i, group ->
        val last = group.stations.last().routeKm
        val next = groups.getOrNull(i + 1)?.stations?.first()?.routeKm
        val end = when {
            next == null -> if (totalKm - last > GAP_MIN_KM) last else totalKm
            next - last > GAP_MIN_KM -> last
            else -> (last + next) / 2
        }
        result.add(RouteStretch.Priced(start, end, group.level, group.stations, group.stations.minOf { it.price }))
        when {
            next == null -> if (end < totalKm) result.add(RouteStretch.NoStation(last, totalKm))
            next - last > GAP_MIN_KM -> result.add(RouteStretch.NoStation(last, next))
        }
        start = next?.let { if (it - last > GAP_MIN_KM) it else end } ?: end
    }
    return result
}

private class Group(val level: PriceLevel, val stations: MutableList<RouteStation>)

/** Consecutive stations with the same level and no long gap between them. */
private fun groupsOf(sorted: List<RouteStation>, bands: PriceBands): List<Group> {
    val groups = ArrayList<Group>()
    var previous: RouteStation? = null
    for (station in sorted) {
        val level = priceLevel(station.price, bands.cheap, bands.expensive)
        val current = groups.lastOrNull()
        val gap = previous != null && station.routeKm - previous.routeKm > GAP_MIN_KM
        if (current == null || current.level != level || gap) {
            groups.add(Group(level, mutableListOf(station)))
        } else {
            current.stations.add(station)
        }
        previous = station
    }
    return groups
}
