package com.example.gasolineras.testing

import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.data.StationRepositoryImpl
import com.example.gasolineras.core.data.toCacheBytes
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random

/**
 * A real [StationRepository] whose cache already holds the given stations under every key the app can ask for
 * ("todas" and "prov-01" to "prov-52") with a fresh timestamp, so no HTTP request is ever made. Call [close] (for
 * example from `@AfterTest`) to delete the temporary directory.
 */
internal class SeededRepository(stations: List<Station>, date: String = "19/10/2026 10:00:00") {

    private val directory = Path(SystemTemporaryDirectory, "gasolineras-seeded-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }

    val repository: StationRepository

    init {
        val cache = StationCache(directory.toString(), nowMs = { NOW_MS })
        val bytes = StationListing(date = date, stations = stations).toCacheBytes()
        cache.save("todas", bytes)
        for (n in 1..52) cache.save("prov-${n.toString().padStart(2, '0')}", bytes)
        repository = StationRepositoryImpl(api = StationApi(createHttpClient()), cache = cache)
    }

    fun close() {
        SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(directory)
    }

    private companion object {
        const val NOW_MS = 1_000_000L
    }
}
