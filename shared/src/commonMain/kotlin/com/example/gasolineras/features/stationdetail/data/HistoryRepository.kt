package com.example.gasolineras.features.stationdetail.data

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.network.HistoryResponse
import com.example.gasolineras.core.network.StationApi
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

data class PricePoint(val date: LocalDate, val price: Double)

/**
 * Evolucion del precio de una gasolinera: un punto cada [paso] dias durante [dias] dias.
 * Cada punto es una peticion pequena (~7 KB, municipio + producto). Los dias pasados no cambian,
 * asi que se guardan en memoria: abrir otra gasolinera del mismo municipio no repite peticiones.
 */
class HistoryRepository(private val api: StationApi) {

    /** (municipio, producto, fecha) -> precio por IDEESS. */
    private val cache = mutableMapOf<String, Map<String, Double>>()
    private val mutex = Mutex()
    private val limit = Semaphore(MAX_CONCURRENT_REQUESTS)

    suspend fun history(
        station: Station,
        fuel: FuelType,
        today: LocalDate,
        days: Int = 30,
        step: Int = 3
    ): List<PricePoint> {
        val results = coroutineScope {
            (days downTo step step step).map { back ->
                async {
                    val date = today.minus(DatePeriod(days = back))
                    runCatching {
                        prices(date, station.municipalityId, fuel.productId)[station.id]
                            ?.let { PricePoint(date, it) }
                    }
                }
            }.awaitAll()
        }
        // Un dia suelto que falle solo deja un hueco; si fallan todos, es un error de verdad.
        if (results.all { it.isFailure }) throw results.first().exceptionOrNull()!!
        return results.mapNotNull { it.getOrNull() }
    }

    /**
     * Un precio por dia durante [dias] dias (para el mejor dia de la semana). Comparte cache con
     * [historico]: los puntos de la grafica ya descargados no se repiten.
     */
    suspend fun daily(station: Station, fuel: FuelType, today: LocalDate, days: Int = 28) =
        history(station, fuel, today, days = days, step = 1)

    private suspend fun prices(date: LocalDate, municipality: String, product: String): Map<String, Double> {
        val key = "$municipality/$product/$date"
        mutex.withLock { cache[key] }?.let { return it }
        val text = limit.withPermit { api.fetchHistoryJson(date.apiFormat(), municipality, product) }
        val response = json.decodeFromString<HistoryResponse>(text)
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
