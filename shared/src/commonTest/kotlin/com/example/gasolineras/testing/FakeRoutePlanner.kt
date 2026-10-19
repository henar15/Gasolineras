package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate

/** In-memory [RoutePlanner]; flip [failure] to make every call throw. */
internal class FakeRoutePlanner(
    var places: List<Place> = emptyList(),
    var route: ComputedRoute? = null,
    var failure: AppError? = null
) : RoutePlanner {
    override suspend fun searchPlaces(text: String, near: GeoCoordinate?): List<Place> =
        failure?.let { throw it } ?: places

    override suspend fun route(origin: GeoCoordinate, destination: GeoCoordinate): ComputedRoute =
        failure?.let { throw it } ?: route ?: throw AppError.RouteNotFound()
}
