package com.example.gasolineras.features.stationdetail.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.network.HistoryResponse
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import com.example.gasolineras.core.network.translateNetworkErrors
import com.example.gasolineras.core.utils.runSuspendCatching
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
import kotlinx.serialization.json.Json

/**
 * Price evolution of a station: one point every [step] days over [days] days. Each point is a small request (~7 KB,
 * municipality + product). Past days do not change, so they are kept in memory: opening another station of the same
 * municipality does not repeat requests.
 */
class HistoryRepositoryImpl(private val api: StationApi) : HistoryRepository {

    /** (municipality, product, date) -> price by IDEESS. */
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
        val results = coroutineScope {
            (days downTo step step step).map { back ->
                async {
                    val date = today.minus(DatePeriod(days = back))
                    runSuspendCatching {
                        prices(date, station.municipalityId, fuel.productId)[station.id]
                            ?.let { PricePoint(date, it) }
                    }
                }
            }.awaitAll()
        }
        // A single failed day only leaves a gap; if all fail, it is a real error.
        if (results.all { it.isFailure }) throw results.first().exceptionOrNull().toAppError()
        return results.mapNotNull { it.getOrNull() }
    }

    /**
     * One price per day over [days] days (for the best day of the week). Shares the cache with [history]: chart
     * points already downloaded are not repeated.
     */
    override suspend fun daily(station: Station, fuel: FuelType, today: LocalDate, days: Int): List<PricePoint> =
        history(station, fuel, today, days = days, step = 1)

    private suspend fun prices(date: LocalDate, municipality: String, product: String): Map<String, Double> {
        val key = "$municipality/$product/$date"
        mutex.withLock { cache[key] }?.let { return it }
        val response = translateNetworkErrors {
            val text = limit.withPermit { api.fetchHistoryJson(date.apiFormat(), municipality, product) }
            json.decodeFromString<HistoryResponse>(text)
        }
        val mapInstance = response.items.mapNotNull { e ->
            e.price.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }?.let { e.id to it }
        }.toMap()
        mutex.withLock { cache[key] = mapInstance }
        return mapInstance
    }

    private fun LocalDate.apiFormat(): String =
        "${day.toString().padStart(2, '0')}-${month.number.toString().padStart(2, '0')}-$year"

    private companion object {
        const val MAX_CONCURRENT_REQUESTS = 4
        val json = Json { ignoreUnknownKeys = true }
    }
}
