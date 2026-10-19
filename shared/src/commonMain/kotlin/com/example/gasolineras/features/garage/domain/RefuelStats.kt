package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.MonthlySpend
import com.example.gasolineras.core.domain.RealConsumption
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.domain.spendByMonth

/** The real consumption of one fuel; null until there are two full refuels with km. */
data class FuelConsumption(val fuel: FuelType, val consumption: RealConsumption?)

/** What the refuels screen shows above the list. */
data class RefuelStats(
    /** One entry per fuel used, in order of appearance (most recent first). */
    val consumptions: List<FuelConsumption>,
    val costPer100Km: Double?,
    /** Spend per month, from most recent to oldest. */
    val months: List<MonthlySpend>
)

fun refuelStats(refuels: List<Refuel>): RefuelStats = RefuelStats(
    consumptions = refuels.map { it.fuel }.distinct().map { FuelConsumption(it, realConsumption(refuels, it)) },
    costPer100Km = costPer100Km(refuels),
    months = spendByMonth(refuels)
)
