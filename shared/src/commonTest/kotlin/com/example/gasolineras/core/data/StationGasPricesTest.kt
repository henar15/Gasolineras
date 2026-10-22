package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.MinistryFixtures
import com.example.gasolineras.testing.network.testHttpClient
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The gas fuels (LPG, CNG, LNG) of a real Ministry response reach the domain through the real repository. */
class StationGasPricesTest {

    private val dir = Path(SystemTemporaryDirectory, "gas-prices-test-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }
    private val cache = StationCache(dir.toString(), FakeClock(1_000_000L))

    @AfterTest
    fun cleanUp() {
        SystemFileSystem.list(dir).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(dir)
    }

    private suspend fun load(): Map<String, Station> {
        val repository = StationRepositoryImpl(
            StationApi(testHttpClient { respond(MinistryFixtures.GAS_FUELS_RESPONSE) }),
            cache
        )
        return repository.load(LoadArea.Provinces(setOf("28"))).stations.associateBy { it.id }
    }

    @Test
    fun `given a station with LPG when loading then the LPG price is read together with the other fuels`() = runTest {
        // WHEN
        val station = assertNotNull(load()[MinistryFixtures.LPG_STATION_ID])

        // THEN
        assertEquals(mapOf(FuelType.LPG to 1.139, FuelType.DIESEL_A to 2.005, FuelType.GASOLINE_95_E5 to 1.809), station.prices)
        assertEquals(40.528028, assertNotNull(station.latitude), 1e-9)
        assertEquals(-3.480944, assertNotNull(station.longitude), 1e-9)
    }

    @Test
    fun `given a natural gas only station when loading then it has CNG and no liquid fuel`() = runTest {
        val station = assertNotNull(load()[MinistryFixtures.CNG_ONLY_STATION_ID])

        assertEquals(mapOf(FuelType.CNG to 1.999), station.prices)
    }

    @Test
    fun `given a station with CNG and LNG when loading then both prices are read`() = runTest {
        val station = assertNotNull(load()[MinistryFixtures.CNG_AND_LNG_STATION_ID])

        assertEquals(mapOf(FuelType.CNG to 1.969, FuelType.LNG to 1.829), station.prices)
    }

    @Test
    fun `given a station without gas fuels when loading then it has none of them`() = runTest {
        val station = assertNotNull(load()[MinistryFixtures.NO_GAS_STATION_ID])

        assertNull(station.prices[FuelType.LPG])
        assertNull(station.prices[FuelType.CNG])
        assertNull(station.prices[FuelType.LNG])
        assertEquals(1.659, station.prices[FuelType.GASOLINE_95_E5])
    }
}
