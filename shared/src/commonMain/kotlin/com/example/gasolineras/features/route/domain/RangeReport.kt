package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.isSoldByLiter

/** A leg without stations is dangerous when it eats more than this share of the range (arriving on reserve is not enough). */
private const val SAFE_RANGE_SHARE = 0.8

/** What the legs without stations mean for the car's range. */
data class RangeReport(
    val isLpg: Boolean,
    /** Km the car can drive on a full tank: both tanks for LPG on a bifuel, the base tank otherwise. */
    val drivingRangeKm: Double,
    /** Km on LPG alone, only for LPG on a bifuel car (the rest of [drivingRangeKm] is gasoline). */
    val lpgOnlyRangeKm: Double?,
    /** The range is known: not for fuels sold by the kilo, nor for LPG on a car that has no LPG. */
    val known: Boolean,
    /** There is no station of the fuel anywhere on the route. */
    val noStationAtAll: Boolean,
    /** The longest gap between two stations (or, if there is none, the longest leg). */
    val longest: LegWithoutStation,
    /** Gaps between two stations longer than the safe share of the range. */
    val dangerous: List<LegWithoutStation>,
    /** From the start to the first station. */
    val firstLeg: LegWithoutStation,
    /** From the last station to the destination. */
    val lastLeg: LegWithoutStation
) {
    val warning: Boolean get() = dangerous.isNotEmpty() || noStationAtAll
}

/**
 * Compares the [legs] without stations with the range of [vehicle] for [fuel]. With LPG on a bifuel the limit is the
 * total range (the car falls back to gasoline on its own), and the LPG only range is reported apart; with the base
 * fuel, that of the base tank. A fuel sold by the kilo (natural gas, hydrogen) has no tank in the car: the range is
 * unknown. The legs at the start and at the destination are reported apart: only the gaps between two stations force
 * the user to fill up earlier. null if there are no legs.
 */
fun rangeReport(legs: List<LegWithoutStation>, fuel: FuelType, vehicle: Vehicle): RangeReport? {
    val firstLeg = legs.firstOrNull() ?: return null
    val isLpg = fuel == FuelType.LPG
    val lpgOnBifuel = isLpg && vehicle.bifuelLpg
    val drivingRange = when {
        lpgOnBifuel -> vehicle.totalRangeKm
        else -> vehicle.tankLiters / vehicle.consumptionL100 * 100.0
    }
    val known = fuel.isSoldByLiter && (!isLpg || vehicle.bifuelLpg)
    val inner = legs.filter { it.from != null && it.until != null }
    val longest = (inner.ifEmpty { legs }).maxBy { it.km }
    return RangeReport(
        isLpg = isLpg,
        drivingRangeKm = drivingRange,
        lpgOnlyRangeKm = if (lpgOnBifuel) vehicle.lpgRangeKm else null,
        known = known,
        noStationAtAll = legs.size == 1 && firstLeg.from == null && firstLeg.until == null,
        longest = longest,
        dangerous = if (known) inner.filter { it.km > drivingRange * SAFE_RANGE_SHARE } else emptyList(),
        firstLeg = firstLeg,
        lastLeg = legs.last()
    )
}
