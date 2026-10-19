package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.MonthlySpend
import com.example.gasolineras.core.domain.RealConsumption
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.domain.estimatedRangeKm
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.domain.spendByMonth

/** What the garage shows about the active car and its refuels. */
data class GarageSummary(
    /** Theoretical range with a full tank. */
    val drivingRangeKm: Int,
    val lastMonth: MonthlySpend?,
    /** null until there are two full refuels with km. */
    val consumption: RealConsumption?,
    val costPer100Km: Double?
)

/**
 * The consumption is computed for one fuel: the base fuel of a bifuel car (LPG refuels do not measure it), otherwise
 * the fuel of the latest refuel, otherwise the one of the profile search.
 */
fun garageSummary(profile: VehicleProfile, refuels: List<Refuel>): GarageSummary {
    val vehicle = profile.vehicle
    val fuel = if (vehicle.bifuelLpg) vehicle.baseFuel else refuels.firstOrNull()?.fuel ?: profile.search.fuel
    return GarageSummary(
        drivingRangeKm = estimatedRangeKm(vehicle.tankLiters, vehicle.consumptionL100),
        lastMonth = spendByMonth(refuels).firstOrNull(),
        consumption = realConsumption(refuels, fuel),
        costPer100Km = costPer100Km(refuels)
    )
}
