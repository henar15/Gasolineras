package com.example.gasolineras.core.network

import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.testing.network.status
import com.example.gasolineras.testing.network.testHttpClient
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RoutesApiTest {

    private val origin = GeoCoordinate(40.65, -4.70)
    private val destination = GeoCoordinate(40.95, -4.12)

    @Test
    fun `given a response without routes when computing a route then it throws RouteNotFound`() = runTest {
        val api = RoutesApi(testHttpClient { respond("""{"routes":[]}""") })

        assertFailsWith<AppError.RouteNotFound> { api.route(origin, destination) }
    }

    @Test
    fun `given a server error when computing a route then it throws ServerError`() = runTest {
        val api = RoutesApi(testHttpClient { status(HttpStatusCode.BadGateway) })

        val error = assertFailsWith<AppError.ServerError> { api.route(origin, destination) }

        assertEquals(502, error.statusCode)
    }

    @Test
    fun `given a network failure when searching places then it throws NetworkUnavailable`() = runTest {
        val api = RoutesApi(testHttpClient { throw IOException("offline") })

        assertFailsWith<AppError.NetworkUnavailable> { api.searchPlaces("Avila", null) }
    }

    @Test
    fun `given a valid answer when searching places then the places are parsed`() = runTest {
        val body = """{"features":[{"geometry":{"coordinates":[-4.70,40.65]},"properties":{"name":"Avila","state":"Castilla y León"}}]}"""
        val api = RoutesApi(testHttpClient { respond(body) })

        val places = api.searchPlaces("Avila", null)

        assertEquals(listOf("Avila"), places.map { it.name })
        assertEquals(GeoCoordinate(40.65, -4.70), places.single().point)
    }
}
