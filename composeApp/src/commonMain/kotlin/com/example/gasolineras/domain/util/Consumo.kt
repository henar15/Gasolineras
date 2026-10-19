package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Repostaje
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import kotlin.math.roundToInt

/** Autonomia teorica en kilometros dados los litros del deposito y el consumo medio a los 100 km. */
fun autonomiaEstimadaKm(litros: Int, l100: Double): Int {
    if (l100 <= 0.0 || litros <= 0) return 0
    return ((litros * 100.0) / l100).roundToInt()
}

data class ConsumoReal(val l100: Double, val km: Int, val litros: Double)

/**
 * Metodo lleno a lleno: entre dos repostajes con el deposito lleno, lo consumido es todo lo que se
 * echo despues del primero (incluido el segundo). Se suman todos los intervalos validos.
 * En un bifuel los km incluyen lo recorrido con el otro combustible, asi que sale algo por debajo.
 */
fun consumoReal(repostajes: List<Repostaje>, combustible: Combustible): ConsumoReal? {
    val conKm = repostajes
        .filter { it.combustible == combustible && it.kmCuentakilometros != null }
        .sortedWith(compareBy({ it.kmCuentakilometros }, { it.fechaMs }))
    var kmTotal = 0
    var litrosTotal = 0.0
    var inicio: Repostaje? = null
    var litrosDesdeInicio = 0.0
    for (r in conKm) {
        val desde = inicio
        if (desde == null) {
            if (r.lleno) inicio = r
            continue
        }
        litrosDesdeInicio += r.litros
        if (r.lleno) {
            val km = r.kmCuentakilometros!! - desde.kmCuentakilometros!!
            if (km > 0) {
                kmTotal += km
                litrosTotal += litrosDesdeInicio
            }
            inicio = r
            litrosDesdeInicio = 0.0
        }
    }
    if (kmTotal <= 0) return null
    return ConsumoReal(litrosTotal / kmTotal * 100.0, kmTotal, litrosTotal)
}

/**
 * Euros cada 100 km con todo lo repostado (todos los combustibles): lo gastado despues del primer
 * repostaje con km, entre los km recorridos desde el.
 */
fun costePor100Km(repostajes: List<Repostaje>): Double? {
    val conKm = repostajes.filter { it.kmCuentakilometros != null }.sortedBy { it.kmCuentakilometros }
    if (conKm.size < 2) return null
    val km = conKm.last().kmCuentakilometros!! - conKm.first().kmCuentakilometros!!
    if (km <= 0) return null
    return conKm.drop(1).sumOf { it.importe } / km * 100.0
}

data class GastoMes(val anio: Int, val mes: Int, val importe: Double, val litros: Double)

/** Gasto por mes natural, del mas reciente al mas antiguo. */
fun gastoPorMes(repostajes: List<Repostaje>, zona: TimeZone = TimeZone.currentSystemDefault()): List<GastoMes> =
    repostajes.groupBy {
        val fecha = Instant.fromEpochMilliseconds(it.fechaMs).toLocalDateTime(zona).date
        fecha.year to fecha.month.number
    }.map { (clave, lista) ->
        GastoMes(clave.first, clave.second, lista.sumOf { it.importe }, lista.sumOf { it.litros })
    }.sortedWith(compareByDescending<GastoMes> { it.anio }.thenByDescending { it.mes })

/**
 * Cuanto se desvia de media cada dia de la semana respecto a la media de su semana (negativo =
 * mas barato). Solo cuentan las semanas con al menos 4 dias con precio; con menos de 2 semanas
 * no hay datos suficientes y devuelve vacio.
 */
fun diferenciaPorDiaSemana(precios: List<Pair<LocalDate, Double>>): Map<DayOfWeek, Double> {
    val semanas = precios.groupBy { (fecha, _) -> fecha.minus(DatePeriod(days = fecha.dayOfWeek.isoDayNumber - 1)) }
        .values
        .filter { it.size >= 4 }
    if (semanas.size < 2) return emptyMap()
    val diferencias = mutableMapOf<DayOfWeek, MutableList<Double>>()
    for (semana in semanas) {
        val media = semana.sumOf { it.second } / semana.size
        for ((fecha, precio) in semana) diferencias.getOrPut(fecha.dayOfWeek) { mutableListOf() }.add(precio - media)
    }
    return diferencias.mapValues { (_, l) -> l.sum() / l.size }
}
