package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.provincesInRadius
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

private const val KM_PER_DEGREE = 111.32

/**
 * Route points closer together than this are discarded: they do not change the result and make the calculation
 * cheaper.
 */
private const val MIN_SEPARATION_KM = 0.15

/** Google encoded polyline (the one OSRM returns with geometries=polyline, precision 5). */
fun decodePolyline(encoded: String, precision: Int = 5): List<GeoCoordinate> {
    val factor = 10.0.pow(precision)
    val points = ArrayList<GeoCoordinate>()
    var i = 0
    var lat = 0
    var lon = 0
    fun next(): Int {
        var result = 0
        var offsetAmount = 0
        var b: Int
        do {
            b = encoded[i++].code - 63
            result = result or ((b and 0x1f) shl offsetAmount)
            offsetAmount += 5
        } while (b >= 0x20)
        return if (result and 1 != 0) (result shr 1).inv() else result shr 1
    }
    while (i < encoded.length) {
        lat += next()
        lon += next()
        points.add(GeoCoordinate(lat / factor, lon / factor))
    }
    return points
}

/** Where a coordinate falls with respect to the route. */
data class Projection(
    /** Route kilometer (from the start) nearest to the point. */
    val routeKm: Double,
    /** Straight-line distance from the point to the route. */
    val detourKm: Double
)

/** Route as a polyline with the accumulated kilometers at each vertex. */
class RouteGeometry(original: List<GeoCoordinate>) {
    val points: List<GeoCoordinate> = simplify(original)
    private val accumulated = DoubleArray(points.size)
    val totalKm: Double

    init {
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            accumulated[i] = accumulated[i - 1] + distanceKm(a.lat, a.lon, b.lat, b.lon)
        }
        totalKm = accumulated.lastOrNull() ?: 0.0
    }

    /** Route point at kilometer [km] (to sample or paint). */
    fun pointAtKm(km: Double): GeoCoordinate {
        if (points.isEmpty()) error("Ruta vacia")
        val target = km.coerceIn(0.0, totalKm)
        var i = 1
        while (i < points.size && accumulated[i] < target) i++
        if (i >= points.size) return points.last()
        val leg = accumulated[i] - accumulated[i - 1]
        val t = if (leg > 0) (target - accumulated[i - 1]) / leg else 0.0
        val a = points[i - 1]
        val b = points[i]
        return GeoCoordinate(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
    }

    /**
     * Projects the point onto the nearest segment (local flat approximation, more than enough for distances of a few
     * km). null if it is farther than [maxDetourKm] from the whole route.
     */
    fun project(lat: Double, lon: Double, maxDetourKm: Double): Projection? {
        var best: Projection? = null
        val marginDegrees = maxDetourKm / KM_PER_DEGREE
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            // Quick discard: the point falls outside the segment box expanded with the margin.
            if (lat < minOf(a.lat, b.lat) - marginDegrees || lat > maxOf(a.lat, b.lat) + marginDegrees) continue
            val marginLon = marginDegrees / cos(a.lat * PI / 180.0)
            if (lon < minOf(a.lon, b.lon) - marginLon || lon > maxOf(a.lon, b.lon) + marginLon) continue

            val lonScale = cos(a.lat * PI / 180.0) * KM_PER_DEGREE
            val bx = (b.lon - a.lon) * lonScale
            val by = (b.lat - a.lat) * KM_PER_DEGREE
            val px = (lon - a.lon) * lonScale
            val py = (lat - a.lat) * KM_PER_DEGREE
            val length2 = bx * bx + by * by
            val t = if (length2 > 0) ((px * bx + py * by) / length2).coerceIn(0.0, 1.0) else 0.0
            val dx = px - t * bx
            val dy = py - t * by
            val detour = sqrt(dx * dx + dy * dy)
            if (detour <= maxDetourKm && (best == null || detour < best.detourKm)) {
                val km = accumulated[i - 1] + t * (accumulated[i] - accumulated[i - 1])
                best = Projection(km, detour)
            }
        }
        return best
    }

    private companion object {
        fun simplify(points: List<GeoCoordinate>): List<GeoCoordinate> {
            if (points.size <= 2) return points
            val result = ArrayList<GeoCoordinate>(points.size / 2)
            result.add(points.first())
            for (i in 1 until points.lastIndex) {
                val last = result.last()
                val p = points[i]
                if (distanceKm(last.lat, last.lon, p.lat, p.lon) >= MIN_SEPARATION_KM) result.add(p)
            }
            result.add(points.last())
            return result
        }
    }
}

data class RouteStation(
    val station: Station,
    val price: Double,
    val routeKm: Double,
    val detourKm: Double
)

/** Stations with [fuel] within [maxDetourKm] of the route, sorted by route km. */
fun stationsOnRoute(
    route: RouteGeometry,
    stations: List<Station>,
    fuel: FuelType,
    maxDetourKm: Double
): List<RouteStation> = stations.mapNotNull { g ->
    val price = g.prices[fuel] ?: return@mapNotNull null
    val lat = g.latitude ?: return@mapNotNull null
    val lon = g.longitude ?: return@mapNotNull null
    route.project(lat, lon, maxDetourKm)?.let { RouteStation(g, price, it.routeKm, it.detourKm) }
}.sortedBy { it.routeKm }

/**
 * Provinces that must be downloaded to cover the route: sampled every 10 km, joining those that touch a circle a bit
 * larger than the search corridor.
 */
fun provincesOnRoute(route: RouteGeometry, marginKm: Double): Set<String> {
    if (route.points.isEmpty()) return emptySet()
    val ids = mutableSetOf<String>()
    var km = 0.0
    while (km <= route.totalKm) {
        val p = route.pointAtKm(km)
        ids += provincesInRadius(p.lat, p.lon, marginKm + 6.0)
        km += 10.0
    }
    val end = route.points.last()
    ids += provincesInRadius(end.lat, end.lon, marginKm + 6.0)
    return ids
}

/** Route leg without any station of the fuel. [from]/[until] null = start/destination. */
data class LegWithoutStation(
    val fromKm: Double,
    val untilKm: Double,
    val from: RouteStation?,
    val until: RouteStation?
) {
    val km: Double get() = untilKm - fromKm
}

/** Gaps between consecutive stations (including start -> first and last -> destination). */
fun legsWithoutStation(onRoute: List<RouteStation>, totalKm: Double): List<LegWithoutStation> {
    val sortedList = onRoute.sortedBy { it.routeKm }
    if (sortedList.isEmpty()) return listOf(LegWithoutStation(0.0, totalKm, null, null))
    val legs = ArrayList<LegWithoutStation>(sortedList.size + 1)
    legs.add(LegWithoutStation(0.0, sortedList.first().routeKm, null, sortedList.first()))
    for (i in 1 until sortedList.size) {
        legs.add(
            LegWithoutStation(sortedList[i - 1].routeKm, sortedList[i].routeKm, sortedList[i - 1], sortedList[i])
        )
    }
    legs.add(LegWithoutStation(sortedList.last().routeKm, totalKm, sortedList.last(), null))
    return legs
}
