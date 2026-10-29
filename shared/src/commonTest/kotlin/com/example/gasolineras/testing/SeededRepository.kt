package com.example.gasolineras.testing

import com.example.gasolineras.core.data.StationRepositoryImpl
import com.example.gasolineras.core.data.toCacheBytes
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import kotlinx.coroutines.CoroutineDispatcher

/**
 * A real [StationRepository] whose cache already holds the given stations under every key the app can ask for
 * ("todas" and "prov-01" to "prov-52") as fresh entries of an in-memory [FakePriceCache], so no HTTP request is ever
 * made and no file is touched (this runs in the browser too). [parsing] must be a dispatcher of the test's scheduler:
 * with the real Dispatchers.Default the parsing could finish after the test and touch an already reset Main.
 */
internal class SeededRepository(
    stations: List<Station>,
    parsing: CoroutineDispatcher,
    date: String = "19/10/2026 10:00:00"
) {

    val repository: StationRepository

    init {
        val cache = FakePriceCache()
        val bytes = StationListing(date = date, stations = stations).toCacheBytes()
        cache.put("todas", bytes)
        for (n in 1..52) cache.put("prov-${n.toString().padStart(2, '0')}", bytes)
        repository = StationRepositoryImpl(api = StationApi(createHttpClient()), cache = cache, parsing = parsing)
    }
}
