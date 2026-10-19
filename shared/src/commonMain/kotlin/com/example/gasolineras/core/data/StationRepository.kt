package com.example.gasolineras.core.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.brandOf
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.network.FuelPricesResponse
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.StationDto
import com.example.gasolineras.core.network.mapNetworkError
import com.example.gasolineras.core.utils.runSuspendCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Which part of Spain to download. */
sealed interface LoadArea {
    /** The whole country (~12 MB): without location, "All" radius or text search. */
    data object All : LoadArea

    /** Only these provinces (INE codes), the ones that touch the user's radius. */
    data class Provinces(val ids: Set<String>) : LoadArea
}

/** [stillOnNetwork] = after this result another one downloaded from the network will arrive. */
data class LoadEvent(val result: Result<StationListing>, val stillOnNetwork: Boolean)

class StationRepository(
    private val api: StationApi,
    private val cache: StationCache
) {

    /**
     * Latest version of every station that has gone through here, whether from the list, a route or the favorites: so
     * the detail can open any of them even if it is not in the current list.
     */
    private val knownOnes = MutableStateFlow<Map<String, Station>>(emptyMap())

    fun knownStation(id: String): Station? = knownOnes.value[id]

    /**
     * For screens that only need the final result (route, calculator, alerts): the most recent that can be obtained.
     * If the network fails but there is cache, the cache is enough.
     */
    suspend fun load(loadArea: LoadArea, forceNetwork: Boolean = false): StationListing {
        var last: StationListing? = null
        var error: AppError? = null
        stations(loadArea, forceNetwork).collect { event ->
            event.result.onSuccess { last = it }.onFailure { error = it.toAppError() }
        }
        return last ?: throw (error ?: AppError.NoDataAvailable())
    }

    /**
     * Stale-while-revalidate by chunks: every province (or "todas") has its own cache. It emits first what is in the
     * cache and, if something is missing or older than 30 min (or [forceNetwork]), downloads only those chunks, in
     * parallel, and emits the set again.
     */
    fun stations(loadArea: LoadArea, forceNetwork: Boolean = false): Flow<LoadEvent> = flow {
        val chunks: List<Chunk> = when (loadArea) {
            LoadArea.All -> listOf(Chunk("todas") { api.fetchAllJson() })
            is LoadArea.Provinces -> loadArea.ids.sorted().map { id ->
                Chunk("prov-$id") { api.fetchProvinceJson(id) }
            }
        }

        val cached = withContext(Dispatchers.Default) {
            chunks.associateWith { t ->
                cache.read(t.key)?.let { e ->
                    runSuspendCatching { e.data.toListing() }.getOrNull()?.let { it to cache.expired(e) }
                }
            }
        }
        val pendingItems = chunks.filter { t -> forceNetwork || cached[t]?.second != false }
        val availableItems = cached.values.mapNotNull { it?.first }
        if (availableItems.isNotEmpty()) {
            emit(LoadEvent(Result.success(merge(availableItems)), stillOnNetwork = pendingItems.isNotEmpty()))
        }
        if (pendingItems.isEmpty()) return@flow

        val network = runSuspendCatching {
            val downloaded = coroutineScope {
                pendingItems.map { t ->
                    async {
                        val listing = parseValue(t.download())
                        // Only what was parsed correctly is stored: a broken response does not overwrite the cache.
                        withContext(Dispatchers.Default) {
                            runSuspendCatching { cache.save(t.key, listing.toCacheBytes()) }
                        }
                        t to listing
                    }
                }.awaitAll().toMap()
            }
            merge(chunks.mapNotNull { t -> downloaded[t] ?: cached[t]?.first })
        }
        emit(LoadEvent(network.mapNetworkError(), stillOnNetwork = false))
    }.onEach { event ->
        event.result.getOrNull()?.let { listing ->
            knownOnes.update { it + listing.stations.associateBy(Station::id) }
        }
    }

    private class Chunk(val key: String, val download: suspend () -> String)

    private fun merge(listings: List<StationListing>): StationListing =
        if (listings.size == 1) {
            listings.single()
        } else {
            StationListing(
                // All provinces come from the same Ministry dump: same date.
                date = listings.first().date,
                stations = listings.flatMap { it.stations }.distinctBy { it.id }
            )
        }

    private suspend fun parseValue(raw: String): StationListing = withContext(Dispatchers.Default) {
        val response = json.decodeFromString<FuelPricesResponse>(raw)
        StationListing(
            date = response.date,
            stations = response.items
                .map { it.toDomain() }
                .distinctBy { it.id } // guarantees unique keys in the list
        )
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

private fun StationDto.toDomain(): Station = Station(
    id = id,
    brandLabel = brandLabel.trim(),
    brand = brandOf(brandLabel),
    address = address.trim(),
    postalCode = postalCode,
    locality = locality.trim(),
    municipality = municipality.trim(),
    province = province.trim(),
    provinceId = provinceId,
    municipalityId = municipalityId,
    margin = margin.trim(),
    schedule = schedule.trim(),
    latitude = latitude.asDouble(),
    longitude = longitude.asDouble(),
    prices = prices()
)

private fun StationDto.prices(): Map<FuelType, Double> = buildMap {
    fun add(fuel: FuelType, value: String) {
        value.toPrice()?.let { put(fuel, it) }
    }
    add(FuelType.GASOLINE_95_E5, gasoline95E5)
    add(FuelType.GASOLINE_95_E10, gasoline95E10)
    add(FuelType.GASOLINE_95_E5_PREMIUM, gasoline95E5Premium)
    add(FuelType.GASOLINE_95_E25, gasoline95E25)
    add(FuelType.GASOLINE_95_E85, gasoline95E85)
    add(FuelType.GASOLINE_98_E5, gasoline98E5)
    add(FuelType.GASOLINE_98_E10, gasoline98E10)
    add(FuelType.RENEWABLE_GASOLINE, renewableGasoline)
    add(FuelType.DIESEL_A, dieselA)
    add(FuelType.DIESEL_PREMIUM, dieselPremium)
    add(FuelType.DIESEL_B, dieselB)
    add(FuelType.RENEWABLE_DIESEL, renewableDiesel)
    add(FuelType.BIODIESEL, biodiesel)
    add(FuelType.LPG, lpg)
    add(FuelType.CNG, cng)
    add(FuelType.LNG, lng)
    add(FuelType.BIOGAS_CNG, biogasCng)
    add(FuelType.BIOGAS_LNG, biogasLng)
    add(FuelType.BIOETHANOL, bioethanol)
    add(FuelType.HYDROGEN, hydrogen)
    add(FuelType.METHANOL, methanol)
    add(FuelType.AMMONIA, ammonia)
    add(FuelType.ADBLUE, adblue)
}

/** The service uses a decimal comma ("1,659") and an empty string when there is no price. */
private fun String.asDouble(): Double? = trim().replace(',', '.').toDoubleOrNull()

private fun String.toPrice(): Double? = asDouble()?.takeIf { it > 0.0 }
