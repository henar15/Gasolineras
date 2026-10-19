package com.example.gasolineras.core.network

import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.features.route.domain.decodePolyline
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Destination search (Photon, by komoot) and route calculation (OSRM). They are the public servers: free and keyless,
 * but with reasonable use. If the app grows, switching the URLs to our own instance or a keyed service does not
 * affect the rest of the code.
 */
class RoutesApi(private val client: HttpClient) : RoutePlanner {

    override suspend fun searchPlaces(text: String, near: GeoCoordinate?): List<Place> = translateNetworkErrors {
        val raw = client.get(PHOTON) {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("q", text)
            parameter("limit", 6)
            // Spain only: it is what the Ministry prices cover.
            parameter("bbox", "-18.5,27.4,4.6,44.0")
            if (near != null) {
                parameter("lat", near.lat)
                parameter("lon", near.lon)
            }
        }.bodyAsText()
        json.decodeFromString<PhotonResponse>(raw).features.mapNotNull { f ->
            val c = f.geometry.coordinates
            if (c.size < 2) return@mapNotNull null
            val p = f.properties
            val name = p.name ?: p.street ?: return@mapNotNull null
            val detail = listOfNotNull(p.city?.takeIf { it != name }, p.county?.takeIf { it != name }, p.state)
                .distinct()
                .joinToString(", ")
            Place(name, detail, GeoCoordinate(c[1], c[0]))
        }.distinctBy { it.name to it.detail }
    }

    override suspend fun route(origin: GeoCoordinate, destination: GeoCoordinate): ComputedRoute = translateNetworkErrors {
        val coordinatesList = "${origin.lon},${origin.lat};${destination.lon},${destination.lat}"
        val raw = client.get("$OSRM/$coordinatesList") {
            header(HttpHeaders.UserAgent, USER_AGENT)
            parameter("overview", "full")
            parameter("geometries", "polyline")
        }.bodyAsText()
        val response = json.decodeFromString<OsrmResponse>(raw)
        val route = response.routes.firstOrNull() ?: throw AppError.RouteNotFound()
        ComputedRoute(decodePolyline(route.geometry), route.distance / 1000.0, route.duration / 60.0)
    }

    private companion object {
        const val PHOTON = "https://photon.komoot.io/api/"
        const val OSRM = "https://router.project-osrm.org/route/v1/driving"
        const val USER_AGENT = "GasolinerasKMP/1.0 (com.example.gasolineras)"
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private class PhotonResponse(val features: List<PhotonFeature> = emptyList())

@Serializable
private class PhotonFeature(val geometry: PhotonGeometry, val properties: PhotonProperties)

@Serializable
private class PhotonGeometry(val coordinates: List<Double> = emptyList())

@Serializable
private class PhotonProperties(
    val name: String? = null,
    val street: String? = null,
    val city: String? = null,
    val county: String? = null,
    val state: String? = null
)

@Serializable
private class OsrmResponse(val routes: List<OsrmRoute> = emptyList())

@Serializable
private class OsrmRoute(
    val geometry: String,
    /** Meters. */
    val distance: Double,
    /** Seconds. */
    val duration: Double
)
