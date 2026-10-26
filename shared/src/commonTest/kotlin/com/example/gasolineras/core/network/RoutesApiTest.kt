package com.example.gasolineras.core.network

import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.testing.network.MockHandler
import com.example.gasolineras.testing.network.status
import com.example.gasolineras.testing.network.testHttpClient
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class RoutesApiTest {

    private val origin = GeoCoordinate(40.65, -4.70)
    private val destination = GeoCoordinate(40.95, -4.12)
    private val photonBody =
        """{"features":[{"geometry":{"coordinates":[-4.70,40.65]},"properties":{"name":"Avila","state":"Castilla y León"}}]}"""
    private val osrmBody = """{"routes":[{"geometry":"_p~iF~ps|U_ulLnnqC","distance":1000.0,"duration":60.0}]}"""

    private fun createApi(identity: ClientIdentity = ClientIdentity(null), handler: MockHandler) =
        RoutesApi(testHttpClient(handler), identity)

    @Test
    fun `given a response without routes when computing a route then it throws RouteNotFound`() = runTest {
        val api = createApi { respond("""{"routes":[]}""") }

        assertFailsWith<AppError.RouteNotFound> { api.route(origin, destination) }
    }

    @Test
    fun `given a server error when computing a route then it throws ServerError`() = runTest {
        val api = createApi { status(HttpStatusCode.BadGateway) }

        val error = assertFailsWith<AppError.ServerError> { api.route(origin, destination) }

        assertEquals(502, error.statusCode)
    }

    @Test
    fun `given a network failure when searching places then it throws NetworkUnavailable`() = runTest {
        val api = createApi { throw IOException("offline") }

        assertFailsWith<AppError.NetworkUnavailable> { api.searchPlaces("Avila", null) }
    }

    @Test
    fun `given a valid answer when searching places then the places are parsed`() = runTest {
        val api = createApi { respond(photonBody) }

        val places = api.searchPlaces("Avila", null)

        assertEquals(listOf("Avila"), places.map { it.name })
        assertEquals(GeoCoordinate(40.65, -4.70), places.single().point)
    }

    @Test
    fun `given a user agent when searching places and computing a route then both requests send it`() = runTest {
        // GIVEN
        val seen = mutableListOf<String?>()
        val api = createApi(ClientIdentity("TestApp/1.0")) { request ->
            seen += request.headers[HttpHeaders.UserAgent]
            respond(if (request.url.host.contains("photon")) photonBody else osrmBody)
        }

        // WHEN
        api.searchPlaces("Avila", null)
        api.route(origin, destination)

        // THEN
        assertEquals(listOf<String?>("TestApp/1.0", "TestApp/1.0"), seen)
    }

    @Test
    fun `given no user agent when searching places and computing a route then neither request sends one`() = runTest {
        // GIVEN: the browser forbids it (CORS preflight of the routing servers rejects the header)
        val seen = mutableListOf<String?>()
        val api = createApi(ClientIdentity(null)) { request ->
            seen += request.headers[HttpHeaders.UserAgent]
            respond(if (request.url.host.contains("photon")) photonBody else osrmBody)
        }

        // WHEN
        api.searchPlaces("Avila", null)
        api.route(origin, destination)

        // THEN
        assertEquals(2, seen.size)
        seen.forEach { assertNull(it) }
    }

    @Test
    fun `given a browser fetch failure when computing a route then it throws NetworkUnavailable`() = runTest {
        // GIVEN: the Js engine reports a rejected fetch (CORS, offline) as a plain kotlin.Error, not an Exception
        val api = createApi { throw Error("Fail to fetch") }

        // WHEN & THEN
        assertFailsWith<AppError.NetworkUnavailable> { api.route(origin, destination) }
    }

    @Test
    fun `given a browser fetch failure when searching places then it throws NetworkUnavailable`() = runTest {
        val api = createApi { throw Error("Fail to fetch") }

        assertFailsWith<AppError.NetworkUnavailable> { api.searchPlaces("Avila", null) }
    }
}
