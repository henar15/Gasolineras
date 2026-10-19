package com.example.gasolineras.domain.util

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val RADIO_TIERRA_KM = 6371.0

private fun Double.aRadianes(): Double = this * PI / 180.0

/** Distancia en linea recta entre dos coordenadas (formula de Haversine), en kilometros. */
fun distanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = (lat2 - lat1).aRadianes()
    val dLon = (lon2 - lon1).aRadianes()
    val a = sin(dLat / 2).pow(2) +
        cos(lat1.aRadianes()) * cos(lat2.aRadianes()) * sin(dLon / 2).pow(2)
    return 2 * RADIO_TIERRA_KM * asin(min(1.0, sqrt(a)))
}

/** Caja aproximada de Espana (peninsula, Baleares y Canarias). */
fun estaEnEspana(lat: Double, lon: Double): Boolean =
    lat in 27.0..44.5 && lon in -19.0..5.0
