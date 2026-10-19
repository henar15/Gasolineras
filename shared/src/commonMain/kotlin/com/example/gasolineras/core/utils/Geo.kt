package com.example.gasolineras.core.utils

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoCoordinate(val lat: Double, val lon: Double)

private const val EARTH_RADIUS_KM = 6371.0

private fun Double.toRadians(): Double = this * PI / 180.0

/** Straight-line distance between two coordinates (Haversine formula), in kilometers. */
fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = (lat2 - lat1).toRadians()
    val dLon = (lon2 - lon1).toRadians()
    val a = sin(dLat / 2).pow(2) +
        cos(lat1.toRadians()) * cos(lat2.toRadians()) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_KM * asin(min(1.0, sqrt(a)))
}

/** Approximate box of Spain (peninsula, Balearic and Canary Islands). */
fun isInSpain(lat: Double, lon: Double): Boolean =
    lat in 27.0..44.5 && lon in -19.0..5.0
