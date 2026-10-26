package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.testing.FakeClock
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StationCacheTest {

    private val dir = Path(SystemTemporaryDirectory, "cache-test-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }
    private val clock = FakeClock(1_000_000L)
    private val cache = StationCache(dir.toString(), clock)

    @AfterTest
    fun reset() {
        SystemFileSystem.list(dir).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(dir)
    }

    @Test
    fun `given no files when reading the cache then it returns null`() = runTest {
        assertNull(cache.read("prov-28"))
    }

    @Test
    fun `given saved bytes when reading them back then they are identical`() = runTest {
        cache.save("prov-28", byteArrayOf(1, 2, 3))
        val entry = cache.read("prov-28")!!
        assertContentEquals(byteArrayOf(1, 2, 3), entry.data)
        assertEquals(1_000_000L, entry.savedAtMs)
    }

    @Test
    fun `given an entry older than 30 minutes when reading then it is expired`() = runTest {
        cache.save("prov-28", byteArrayOf(0))
        val entry = cache.read("prov-28")!!
        clock.advance(29 * 60 * 1000L)
        assertFalse(cache.expired(entry))
        clock.advance(2 * 60 * 1000L)
        assertTrue(cache.expired(entry))
    }

    @Test
    fun `given a listing with null prices and coordinates when encoding and decoding then they are preserved`() {
        val original = StationListing(
            date = "13/10/2026 10:00:00",
            stations = listOf(
                Station(
                    id = "1", brandLabel = "REPSOL", brand = "REPSOL", address = "C/ Mayor 1",
                    postalCode = "28001", locality = "Madrid", municipality = "Madrid", province = "MADRID", provinceId = "28", municipalityId = "4354", margin = "D",
                    schedule = "L-D: 24H", latitude = 40.4, longitude = null,
                    prices = mapOf(FuelType.DIESEL_A to 1.459, FuelType.ADBLUE to 0.899)
                )
            )
        )
        assertEquals(original, original.toCacheBytes().toListing())
    }
}
