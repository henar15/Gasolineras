package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.MonthlySpend
import com.example.gasolineras.core.domain.RealConsumption
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.domain.spendByMonth
import com.example.gasolineras.core.domain.withMeasuredLpg
import kotlin.math.roundToInt

/** What the garage shows about the active car and its refuels. */
data class GarageSummary(
    /** Theoretical range with full tanks (both tanks on a bifuel car, with the measured LPG when there is one). */
    val drivingRangeKm: Int,
    val lastMonth: MonthlySpend?,
    /** null until there are two full refuels with km. */
    val consumption: RealConsumption?,
    /** On a bifuel the consumption is the base fuel burned while driving on LPG (mostly cold starts), not alone. */
    val consumptionWithLpg: Boolean,
    val costPer100Km: Double?,
    /** LPG burned per 100 km measured between full LPG refuels; null without two of them or without LPG. */
    val lpgConsumption: RealConsumption? = null
)

/**
 * The consumption is computed for one fuel: the base fuel of a bifuel car (LPG refuels do not measure it), otherwise
 * the fuel of the latest refuel, otherwise the one of the profile search. On a bifuel car that figure is the
 * gasoline burned while driving on LPG, not the car's overall consumption.
 */
fun garageSummary(profile: VehicleProfile, refuels: List<Refuel>): GarageSummary {
    val vehicle = profile.vehicle
    val fuel = if (vehicle.bifuelLpg) vehicle.baseFuel else refuels.firstOrNull()?.fuel ?: profile.search.fuel
    val lpg = if (vehicle.bifuelLpg) realConsumption(refuels, FuelType.LPG) else null
    return GarageSummary(
        drivingRangeKm = vehicle.withMeasuredLpg(lpg?.l100).totalRangeKm.roundToInt(),
        lastMonth = spendByMonth(refuels).firstOrNull(),
        consumption = realConsumption(refuels, fuel),
        consumptionWithLpg = vehicle.bifuelLpg,
        costPer100Km = costPer100Km(refuels),
        lpgConsumption = lpg
    )
}
