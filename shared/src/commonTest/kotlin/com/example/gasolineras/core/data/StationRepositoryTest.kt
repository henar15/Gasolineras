package com.example.gasolineras.core.data

import com.example.gasolineras.core.data.StationRepositoryImpl
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.network.MockHandler
import com.example.gasolineras.testing.network.status
import com.example.gasolineras.testing.network.testHttpClient
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StationRepositoryTest {

    private val dir = Path(SystemTemporaryDirectory, "repo-test-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }
    private val clock = FakeClock(1_000_000L)
    private val cache = StationCache(dir.toString(), clock)

    @AfterTest
    fun cleanUp() {
        SystemFileSystem.list(dir).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(dir)
    }

    private fun createRepository(handler: MockHandler) = StationRepositoryImpl(StationApi(testHttpClient(handler)), cache)

    @Test
    fun `given a server error and no cache when loading then it throws ServerError`() = runTest {
        val repository = createRepository { status(HttpStatusCode.InternalServerError) }

        val error = assertFailsWith<AppError.ServerError> { repository.load(LoadArea.All) }

        assertEquals(500, error.statusCode)
    }

    @Test
    fun `given a client error when loading then it throws ServerError with that status`() = runTest {
        val repository = createRepository { status(HttpStatusCode.NotFound) }

        val error = assertFailsWith<AppError.ServerError> { repository.load(LoadArea.Provinces(setOf("05"))) }

        assertEquals(404, error.statusCode)
    }

    @Test
    fun `given a network failure and no cache when loading then it throws NetworkUnavailable`() = runTest {
        val repository = createRepository { throw IOException("no route to host") }

        assertFailsWith<AppError.NetworkUnavailable> { repository.load(LoadArea.All) }
    }

    @Test
    fun `given a malformed body when loading then it throws InvalidResponse`() = runTest {
        val repository = createRepository { respond("this is not json") }

        assertFailsWith<AppError.InvalidResponse> { repository.load(LoadArea.All) }
    }

    @Test
    fun `given a failing network and a stale cache when loading then the cached listing is returned`() = runTest {
        cache.save("todas", StationListing("13/10/2026 10:00:00", listOf(sampleStation())).toCacheBytes())
        clock.advance(StationCache.TTL_MS + 1)
        val repository = createRepository { throw IOException("offline") }

        val listing = repository.load(LoadArea.All)

        assertEquals(listOf("1"), listing.stations.map { it.id })
    }

    @Test
    fun `given a valid response when loading then the stations are parsed and cached`() = runTest {
        val repository = createRepository { respond(MINIMAL_RESPONSE) }

        val listing = repository.load(LoadArea.All)

        assertEquals(listOf("42"), listing.stations.map { it.id })
        assertEquals(1.659, listing.stations.single().prices[FuelType.GASOLINE_95_E5])
        assertEquals(listOf("42"), cache.read("todas")?.data?.toListing()?.stations?.map { it.id })
    }

    private fun sampleStation() = Station(
        id = "1", brandLabel = "X", brand = "OTRAS", address = "", postalCode = "", locality = "", municipality = "",
        province = "", provinceId = "05", municipalityId = "1", margin = "", schedule = "",
        latitude = null, longitude = null, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.5)
    )

    private companion object {
        const val MINIMAL_RESPONSE =
            """{"Fecha":"13/10/2026 10:00:00","ListaEESSPrecio":[{"IDEESS":"42","IDMunicipio":"7","IDProvincia":"05","Rótulo":"REPSOL","Precio Gasolina 95 E5":"1,659"}],"ResultadoConsulta":"OK"}"""
    }
}
