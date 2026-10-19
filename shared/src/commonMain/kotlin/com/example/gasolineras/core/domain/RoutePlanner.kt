package com.example.gasolineras.core.domain

import com.example.gasolineras.core.utils.GeoCoordinate

data class Place(val name: String, val detail: String, val point: GeoCoordinate)

data class ComputedRoute(val points: List<GeoCoordinate>, val km: Double, val minutes: Double)

/** Destination search and route calculation. Throws [com.example.gasolineras.core.error.AppError]. */
interface RoutePlanner {
    suspend fun searchPlaces(text: String, near: GeoCoordinate?): List<Place>

    suspend fun route(origin: GeoCoordinate, destination: GeoCoordinate): ComputedRoute
}
