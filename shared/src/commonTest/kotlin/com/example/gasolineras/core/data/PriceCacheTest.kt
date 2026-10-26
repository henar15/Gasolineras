package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.testing.FakePriceCache
import com.example.gasolineras.testing.network.MockHandler
import com.example.gasolineras.testing.network.testHttpClient
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PriceCacheTest {

    private fun createRepository(cache: PriceCache, handler: MockHandler) =
        StationRepositoryImpl(StationApi(testHttpClient(handler)), cache)

    @Test
    fun `given no cache when loading then it asks the network and does not fail`() = runTest {
        // GIVEN a repository without cache (web) and a server that answers
        val repository = createRepository(NoPriceCache) { respond(MINIMAL_RESPONSE) }

        // WHEN loading
        val listing = repository.load(LoadArea.All)

        // THEN the network answer is returned
        assertEquals(listOf("42"), listing.stations.map { it.id })
    }

    @Test
    fun `given no cache when loading twice then it asks the network both times`() = runTest {
        // GIVEN a repository without cache and a counter of requests
        var requests = 0
        val repository = createRepository(NoPriceCache) {
            requests++
            respond(MINIMAL_RESPONSE)
        }

        // WHEN loading twice
        repository.load(LoadArea.All)
        repository.load(LoadArea.All)

        // THEN nothing was reused
        assertEquals(2, requests)
    }

    @Test
    fun `given no cache when reading and saving then it never stores anything and always counts as expired`() = runTest {
        // GIVEN no cache
        NoPriceCache.save("todas", byteArrayOf(1, 2, 3))

        // WHEN reading
        val entry = NoPriceCache.read("todas")

        // THEN it is a miss, and any entry is expired
        assertNull(entry)
        assertTrue(NoPriceCache.expired(CacheEntry(byteArrayOf(), savedAtMs = Long.MAX_VALUE)))
    }

    @Test
    fun `given a fresh entry in the cache when loading then the network is not asked`() = runTest {
        // GIVEN a fake cache with a fresh listing and a server that must not be reached
        val cache = FakePriceCache()
        cache.save("todas", StationListing("13/10/2026 10:00:00", listOf(sampleStation())).toCacheBytes())
        val repository = createRepository(cache) { error("The network must not be asked") }

        // WHEN loading
        val listing = repository.load(LoadArea.All)

        // THEN the cached listing is returned
        assertEquals(listOf("1"), listing.stations.map { it.id })
    }

    @Test
    fun `given an empty cache when loading then the downloaded listing is saved in it`() = runTest {
        // GIVEN an empty fake cache and a server that answers
        val cache = FakePriceCache()
        val repository = createRepository(cache) { respond(MINIMAL_RESPONSE) }

        // WHEN loading
        repository.load(LoadArea.All)

        // THEN the listing was saved under its key
        val entry = assertNotNull(cache.read("todas"))
        assertEquals(listOf("42"), entry.data.toListing().stations.map { it.id })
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
