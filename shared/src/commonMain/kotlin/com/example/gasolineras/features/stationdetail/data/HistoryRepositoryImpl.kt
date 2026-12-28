package com.example.gasolineras.features.stationdetail.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.network.HistoryResponse
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.translateNetworkErrors
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Price evolution of a station: one point every [step] days over [days] days. Each point is a small request (~7 KB,
 * municipality + product). Past days do not change, so they are kept in memory and persisted in Room ([dao]) to
 * survive restarts and Ministry 503 outages.
 */
class HistoryRepositoryImpl(
    private val api: StationApi,
    private val dao: HistoryDao? = null
) : HistoryRepository {

    /** (municipality, product, dateIso) -> price by IDEESS. */
    private val cache = mutableMapOf<String, Map<String, Double>>()
    private val mutex = Mutex()
    private val limit = Semaphore(MAX_CONCURRENT_REQUESTS)

    override suspend fun history(
        station: Station,
        fuel: FuelType,
        today: LocalDate,
        days: Int,
        step: Int
    ): List<PricePoint> {
        val dates = (days downTo step step step).map { back -> today.minus(DatePeriod(days = back)) }
        warmFromDisk(station.municipalityId, fuel.productId, dates)
        val results = coroutineScope {
            dates.map { date ->
                async {
                    runSuspendCatching {
                        prices(date, station.municipalityId, fuel.productId)[station.id]
                            ?.let { PricePoint(date, it) }
                    }
                }
            }.awaitAll()
        }
        // A single failed day only leaves a gap; if all fail, it is a real error.
        if (results.all { it.isFailure }) throw results.first().exceptionOrNull().toAppError()
        if (dao != null) {
            val cutoff = today.minus(DatePeriod(days = RETENTION_DAYS)).toString()
            runSuspendCatching { dao.deleteOlderThan(cutoff) }
        }
        return results.mapNotNull { it.getOrNull() }
    }

    /**
     * One price per day over [days] days (for the best day of the week). Shares the cache with [history]: chart
     * points already downloaded are not repeated.
     */
    override suspend fun daily(station: Station, fuel: FuelType, today: LocalDate, days: Int): List<PricePoint> =
        history(station, fuel, today, days = days, step = 1)

    private suspend fun warmFromDisk(municipality: String, product: String, dates: List<LocalDate>) {
        val localDao = dao ?: return
        val missingIso = mutex.withLock {
            dates.map { it.toString() }.filter { keyOf(municipality, product, it) !in cache }
        }
        val decoded = if (missingIso.isEmpty()) {
            emptyList()
        } else {
            runSuspendCatching { localDao.findSlices(municipality, product, missingIso) }.getOrNull().orEmpty()
                .mapNotNull { row ->
                    runSuspendCatching { json.decodeFromString<Map<String, Double>>(row.pricesJson) }.getOrNull()
                        ?.let { keyOf(municipality, product, row.dateIso) to it }
                }
        }
        if (decoded.isNotEmpty()) {
            mutex.withLock {
                decoded.forEach { (key, prices) ->
                    if (key !in cache) cache[key] = prices
                }
            }
        }
    }

    private suspend fun prices(date: LocalDate, municipality: String, product: String): Map<String, Double> {
        val dateIso = date.toString()
        val key = keyOf(municipality, product, dateIso)
        mutex.withLock { cache[key] }?.let { return it }
        val response = translateNetworkErrors {
            val text = limit.withPermit { api.fetchHistoryJson(date.apiFormat(), municipality, product) }
            json.decodeFromString<HistoryResponse>(text)
        }
        val mapInstance = response.items.mapNotNull { e ->
            e.price.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }?.let { e.id to it }
        }.toMap()
        mutex.withLock { cache[key] = mapInstance }
        if (dao != null) {
            runSuspendCatching {
                dao.upsert(HistoryCacheEntity(municipality, product, dateIso, json.encodeToString(mapInstance)))
            }
        }
        return mapInstance
    }

    private fun keyOf(municipality: String, product: String, dateIso: String): String =
        "$municipality/$product/$dateIso"

    private fun LocalDate.apiFormat(): String =
        "${day.toString().padStart(2, '0')}-${month.number.toString().padStart(2, '0')}-$year"

    private companion object {
        const val MAX_CONCURRENT_REQUESTS = 4
        const val RETENTION_DAYS = 45
        val json = Json { ignoreUnknownKeys = true }
    }
}
