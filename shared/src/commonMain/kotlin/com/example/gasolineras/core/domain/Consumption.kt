package com.example.gasolineras.core.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Instant

/** Theoretical range in kilometers given the tank liters and the average consumption per 100 km. */
fun estimatedRangeKm(liters: Int, l100: Double): Int {
    if (l100 <= 0.0 || liters <= 0) return 0
    return ((liters * 100.0) / l100).roundToInt()
}

data class RealConsumption(val l100: Double, val km: Int, val liters: Double)

/**
 * Full-to-full method: between two refuels with a full tank, what was consumed is everything poured in after the
 * first one (including the second). All valid intervals are summed. In a bifuel the km include what was driven with
 * the other fuel, so for each of its fuels the result is an average over all the km, not the consumption on that fuel
 * alone: for LPG it is the LPG mode (what `lpgConsumptions` wants), and for the base fuel of a car that runs mostly on
 * LPG it is the few liters of the cold starts.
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

/** The LPG mode consumption measured between full LPG refuels (see [realConsumption]); null without two of them. */
fun measuredLpgL100(refuels: List<Refuel>): Double? = realConsumption(refuels, FuelType.LPG)?.l100

/**
 * The car with its measured LPG consumption instead of the one from its data, so that the range is the real one. Only
 * a bifuel takes it, and only inside [Vehicle.LPG_CONSUMPTION_RANGE]: a half tank logged as full gives an absurd figure.
 */
fun Vehicle.withMeasuredLpg(l100: Double?): Vehicle =
    if (bifuelLpg && l100 != null && l100 in Vehicle.LPG_CONSUMPTION_RANGE) copy(lpgConsumptionL100 = l100) else this

/**
 * Euros per 100 km with everything refueled (all fuels): what was spent after the first refuel with km, divided by
 * the km driven since then.
 */
fun costPer100Km(refuels: List<Refuel>): Double? {
    val withKm = refuels.filter { it.odometerKm != null }.sortedBy { it.odometerKm }
    if (withKm.size < 2) return null
    val km = withKm.last().odometerKm!! - withKm.first().odometerKm!!
    if (km <= 0) return null
    return withKm.drop(1).sumOf { it.amount } / km * 100.0
}

data class MonthlySpend(val year: Int, val month: Int, val amount: Double, val liters: Double)

/** Spend per calendar month, from most recent to oldest. */
fun spendByMonth(refuels: List<Refuel>, area: TimeZone = TimeZone.currentSystemDefault()): List<MonthlySpend> =
    refuels.groupBy {
        val date = Instant.fromEpochMilliseconds(it.dateMs).toLocalDateTime(area).date
        date.year to date.month.number
    }.map { (key, items) ->
        MonthlySpend(key.first, key.second, items.sumOf { it.amount }, items.sumOf { it.liters })
    }.sortedWith(compareByDescending<MonthlySpend> { it.year }.thenByDescending { it.month })

/**
 * How much each weekday deviates on average from the average of its own week (negative = cheaper). Only weeks with at
 * least 4 days with a price count; with fewer than 2 weeks there is not enough data and it returns empty.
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
