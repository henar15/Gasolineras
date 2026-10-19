package com.example.gasolineras.data.repository

import com.example.gasolineras.data.remote.GasolineraApi
import com.example.gasolineras.data.remote.HistoricoResponse
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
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

data class PuntoPrecio(val fecha: LocalDate, val precio: Double)

/**
 * Evolucion del precio de una gasolinera: un punto cada [paso] dias durante [dias] dias.
 * Cada punto es una peticion pequena (~7 KB, municipio + producto). Los dias pasados no cambian,
 * asi que se guardan en memoria: abrir otra gasolinera del mismo municipio no repite peticiones.
 */
class HistoricoRepository(private val api: GasolineraApi) {

    /** (municipio, producto, fecha) -> precio por IDEESS. */
    private val cache = mutableMapOf<String, Map<String, Double>>()
    private val mutex = Mutex()
    private val limite = Semaphore(MAX_PETICIONES_A_LA_VEZ)

    suspend fun historico(
        gasolinera: Gasolinera,
        combustible: Combustible,
        hoy: LocalDate,
        dias: Int = 30,
        paso: Int = 3
    ): List<PuntoPrecio> {
        val resultados = coroutineScope {
            (dias downTo paso step paso).map { atras ->
                async {
                    val fecha = hoy.minus(DatePeriod(days = atras))
                    runCatching {
                        precios(fecha, gasolinera.idMunicipio, combustible.idProducto)[gasolinera.id]
                            ?.let { PuntoPrecio(fecha, it) }
                    }
                }
            }.awaitAll()
        }
        // Un dia suelto que falle solo deja un hueco; si fallan todos, es un error de verdad.
        if (resultados.all { it.isFailure }) throw resultados.first().exceptionOrNull()!!
        return resultados.mapNotNull { it.getOrNull() }
    }

    /**
     * Un precio por dia durante [dias] dias (para el mejor dia de la semana). Comparte cache con
     * [historico]: los puntos de la grafica ya descargados no se repiten.
     */
    suspend fun diario(gasolinera: Gasolinera, combustible: Combustible, hoy: LocalDate, dias: Int = 28) =
        historico(gasolinera, combustible, hoy, dias = dias, paso = 1)

    private suspend fun precios(fecha: LocalDate, municipio: String, producto: String): Map<String, Double> {
        val clave = "$municipio/$producto/$fecha"
        mutex.withLock { cache[clave] }?.let { return it }
        val texto = limite.withPermit { api.obtenerHistoricoJson(fecha.formatoApi(), municipio, producto) }
        val respuesta = json.decodeFromString<HistoricoResponse>(texto)
        val mapa = respuesta.lista.mapNotNull { e ->
            e.precio.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }?.let { e.id to it }
        }.toMap()
        mutex.withLock { cache[clave] = mapa }
        return mapa
    }

    private fun LocalDate.formatoApi(): String =
        "${day.toString().padStart(2, '0')}-${month.number.toString().padStart(2, '0')}-$year"

    private companion object {
        const val MAX_PETICIONES_A_LA_VEZ = 4
        val json = Json { ignoreUnknownKeys = true }
    }
}
