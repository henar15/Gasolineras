package com.example.gasolineras.testing

import com.example.gasolineras.data.local.CacheEstaciones
import com.example.gasolineras.data.local.aBytesCache
import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.createHttpClient
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.ListadoGasolineras
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random

/**
 * A real [GasolineraRepository] whose cache already holds the given stations under every key the app can ask for
 * ("todas" and "prov-01" to "prov-52") with a fresh timestamp, so no HTTP request is ever made.
 * Call [close] (for example from `@AfterTest`) to delete the temporary directory.
 */
internal class SeededRepository(stations: List<Gasolinera>, date: String = "19/10/2026 10:00:00") {

    private val directory = Path(SystemTemporaryDirectory, "gasolineras-seeded-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }

    val repository: GasolineraRepository

    init {
        val cache = CacheEstaciones(directory.toString(), ahoraMs = { NOW_MS })
        val bytes = ListadoGasolineras(fecha = date, gasolineras = stations).aBytesCache()
        cache.guardar("todas", bytes)
        for (n in 1..52) cache.guardar("prov-${n.toString().padStart(2, '0')}", bytes)
        repository = GasolineraRepository(api = GasolineraApi(createHttpClient()), cache = cache)
    }

    fun close() {
        SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(directory)
    }

    private companion object {
        const val NOW_MS = 1_000_000L
    }
}
