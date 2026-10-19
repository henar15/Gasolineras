package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.FuelType
import com.example.gasolineras.domain.model.Refuel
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
fun estimatedRangeKm(liters: Int, l100: Double): Int {
    if (l100 <= 0.0 || liters <= 0) return 0
    return ((liters * 100.0) / l100).roundToInt()
}

data class RealConsumption(val l100: Double, val km: Int, val liters: Double)

/**
 * Metodo lleno a lleno: entre dos repostajes con el deposito lleno, lo consumido es todo lo que se
 * echo despues del primero (incluido el segundo). Se suman todos los intervalos validos.
 * En un bifuel los km incluyen lo recorrido con el otro combustible, asi que sale algo por debajo.
 */
fun realConsumption(refuels: List<Refuel>, fuel: FuelType): RealConsumption? {
    val withKm = refuels
        .filter { it.fuel == fuel && it.odometerKm != null }
        .sortedWith(compareBy({ it.odometerKm }, { it.dateMs }))
    var totalKm = 0
    var totalLiters = 0.0
    var start: Refuel? = null
    var litersSinceStart = 0.0
    for (r in withKm) {
        val from = start
        if (from == null) {
            if (r.full) start = r
            continue
        }
        litersSinceStart += r.liters
        if (r.full) {
            val km = r.odometerKm!! - from.odometerKm!!
            if (km > 0) {
                totalKm += km
                totalLiters += litersSinceStart
            }
            start = r
            litersSinceStart = 0.0
        }
    }
    if (totalKm <= 0) return null
    return RealConsumption(totalLiters / totalKm * 100.0, totalKm, totalLiters)
}

/**
 * Euros cada 100 km con todo lo repostado (todos los combustibles): lo gastado despues del primer
 * repostaje con km, entre los km recorridos desde el.
 */
fun costPer100Km(refuels: List<Refuel>): Double? {
    val withKm = refuels.filter { it.odometerKm != null }.sortedBy { it.odometerKm }
    if (withKm.size < 2) return null
    val km = withKm.last().odometerKm!! - withKm.first().odometerKm!!
    if (km <= 0) return null
    return withKm.drop(1).sumOf { it.amount } / km * 100.0
}

data class MonthlySpend(val year: Int, val month: Int, val amount: Double, val liters: Double)

/** Gasto por mes natural, del mas reciente al mas antiguo. */
fun spendByMonth(refuels: List<Refuel>, area: TimeZone = TimeZone.currentSystemDefault()): List<MonthlySpend> =
    refuels.groupBy {
        val date = Instant.fromEpochMilliseconds(it.dateMs).toLocalDateTime(area).date
        date.year to date.month.number
    }.map { (key, items) ->
        MonthlySpend(key.first, key.second, items.sumOf { it.amount }, items.sumOf { it.liters })
    }.sortedWith(compareByDescending<MonthlySpend> { it.year }.thenByDescending { it.month })

/**
 * Cuanto se desvia de media cada dia de la semana respecto a la media de su semana (negativo =
 * mas barato). Solo cuentan las semanas con al menos 4 dias con precio; con menos de 2 semanas
 * no hay datos suficientes y devuelve vacio.
 */
fun differenceByWeekday(prices: List<Pair<LocalDate, Double>>): Map<DayOfWeek, Double> {
    val weeks = prices.groupBy { (date, _) -> date.minus(DatePeriod(days = date.dayOfWeek.isoDayNumber - 1)) }
        .values
        .filter { it.size >= 4 }
    if (weeks.size < 2) return emptyMap()
    val differences = mutableMapOf<DayOfWeek, MutableList<Double>>()
    for (week in weeks) {
        val average = week.sumOf { it.second } / week.size
        for ((date, price) in week) differences.getOrPut(date.dayOfWeek) { mutableListOf() }.add(price - average)
    }
    return differences.mapValues { (_, l) -> l.sum() / l.size }
}
