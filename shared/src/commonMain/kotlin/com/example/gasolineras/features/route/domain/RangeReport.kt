package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.isSoldByLiter

/** A leg without stations is dangerous when it eats more than this share of the range (arriving on reserve is not enough). */
private const val SAFE_RANGE_SHARE = 0.8

/** Why the range cannot be checked. */
enum class RangeUnknown {
    /** LPG on a car that has no LPG tank. */
    NO_LPG_ON_CAR,

    /** Natural gas, biogas or hydrogen: the car has no tank of a fuel sold by the kilo. */
    SOLD_BY_KILO,

    /** The car data gives no range (consumption 0). */
    NO_CONSUMPTION
}

/** What the legs without stations mean for the car's range. */
data class RangeReport(
    /** Km the car can drive on a full tank: both tanks for LPG on a bifuel, the base tank otherwise. */
    val drivingRangeKm: Double,
    /** Km on LPG alone, only for LPG on a bifuel car (the rest of [drivingRangeKm] is gasoline). */
    val lpgOnlyRangeKm: Double?,
    /** Why the range is unknown; null when it is known. */
    val unknown: RangeUnknown?,
    /** There is no station of the fuel anywhere on the route. */
    val noStationAtAll: Boolean,
    /** The longest gap between two stations (or, if there is none, the longest leg). */
    val longest: LegWithoutStation,
    /** Gaps between two stations longer than the safe share of the range. */
    val dangerous: List<LegWithoutStation>,
    /** From the start to the first station. */
    val firstLeg: LegWithoutStation,
    /** From the last station to the destination. */
    val lastLeg: LegWithoutStation,
    /** With LPG on a bifuel, the longest gap the LPG alone does not cover; null when it always reaches. */
    val lpgShortfall: LpgShortfall? = null
) {
    /** The range is known: the legs can be compared with it. */
    val known: Boolean get() = unknown == null

    val warning: Boolean get() = dangerous.isNotEmpty() || noStationAtAll
}

/**
 * Compares the [legs] without stations with the range of [vehicle] for [fuel]. With LPG on a bifuel the limit is the
 * total range (the car falls back to gasoline on its own), and the LPG only range is reported apart; with the base
 * fuel, that of the base tank. The range is unknown ([RangeUnknown]) for a fuel sold by the kilo (natural gas,
 * hydrogen: no tank in the car), for LPG on a car without LPG and for a car without consumption (never infinite). The legs at the start and at the destination are reported apart: only the gaps between two stations force
 * the user to fill up earlier. null if there are no legs.
 */
fun rangeReport(legs: List<LegWithoutStation>, fuel: FuelType, vehicle: Vehicle): RangeReport? {
    val firstLeg = legs.firstOrNull() ?: return null
    val isLpg = fuel == FuelType.LPG
    val lpgOnBifuel = isLpg && vehicle.bifuelLpg
    val rawRange = if (lpgOnBifuel) vehicle.totalRangeKm else vehicle.primaryRangeKm
    val drivingRange = rawRange.takeIf { it.isFinite() } ?: 0.0
    val unknown = unknownReason(fuel, vehicle, drivingRange)
    val inner = legs.filter { it.from != null && it.until != null }
    val longest = (inner.ifEmpty { legs }).maxBy { it.km }
    return RangeReport(
        drivingRangeKm = drivingRange,
        lpgOnlyRangeKm = if (lpgOnBifuel && unknown == null) vehicle.lpgRangeKm else null,
        unknown = unknown,
        noStationAtAll = legs.size == 1 && firstLeg.from == null && firstLeg.until == null,
        longest = longest,
        dangerous = if (unknown == null) inner.filter { it.km > drivingRange * SAFE_RANGE_SHARE } else emptyList(),
        firstLeg = firstLeg,
        lastLeg = legs.last(),
        lpgShortfall = if (lpgOnBifuel && unknown == null) lpgShortfall(inner, vehicle.lpgRangeKm) else null
    )
}

/**
 * The longest gap between two LPG stations that a full LPG tank does not cover: filling up with LPG at its first
 * station, the car does [gasolineKm] on gasoline (it switches on its own, so it is not a danger).
 */
data class LpgShortfall(val gap: LegWithoutStation, val gasolineKm: Double)

private fun lpgShortfall(inner: List<LegWithoutStation>, lpgRangeKm: Double): LpgShortfall? =
    inner.filter { it.km > lpgRangeKm }.maxByOrNull { it.km }?.let { LpgShortfall(it, it.km - lpgRangeKm) }

private fun unknownReason(fuel: FuelType, vehicle: Vehicle, drivingRange: Double): RangeUnknown? = when {
    !fuel.isSoldByLiter -> RangeUnknown.SOLD_BY_KILO
    fuel == FuelType.LPG && !vehicle.bifuelLpg -> RangeUnknown.NO_LPG_ON_CAR
    drivingRange <= 0.0 -> RangeUnknown.NO_CONSUMPTION
    else -> null
}
