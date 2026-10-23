package com.example.gasolineras.features.lpg.domain

import com.example.gasolineras.core.domain.ROAD_FACTOR
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.realCost
import kotlin.math.max

/** A candidate station to refuel a specific fuel. */
data class RefuelOption(
    val station: Station,
    val price: Double,
    /** null if the location is not known. */
    val distanceKm: Double?
)

/**
 * The one that comes out cheapest filling [liters] and counting the round-trip detour, same as the "Best" order of
 * the list. A cheap station 20 km away may not be worth it compared with a nearby one.
 */
fun bestOption(options: List<RefuelOption>, liters: Double, consumptionL100: Double): RefuelOption? =
    options.minByOrNull { fillUpCost(it, liters, consumptionL100) }

/** What filling [liters] at [option] costs, the detour included: the same calculation as the list ([realCost]). */
fun fillUpCost(option: RefuelOption, liters: Double, consumptionL100: Double): Double =
    realCost(option.price, option.distanceKm ?: 0.0, liters, consumptionL100)

data class BifuelComparison(
    /** Euros per 100 km, including the detour to refuel spread over how long the tank lasts. */
    val primaryCost100: Double,
    val lpgCost100: Double,
    /** Positive = the LPG mode comes out cheaper. */
    val savings100: Double,
    /** Savings compared with using only the primary fuel, from 0 to 1 (negative if LPG comes out more expensive). */
    val relativeSavings: Double,
    /** Above this LPG price it stops being worth it (with today's price of the primary). */
    val lpgPriceLimit: Double,
    val tripKm: Double,
    val primaryTripCost: Double,
    val lpgTripCost: Double
) {
    val worthIt: BifuelFuel get() = if (savings100 > 0) BifuelFuel.LPG else BifuelFuel.PRIMARY
    val tripSavings: Double get() = primaryTripCost - lpgTripCost
}

/** PRIMARY = gasoline or diesel (depending on the car). */
enum class BifuelFuel { PRIMARY, LPG }

/**
 * Compares using only the primary fuel or LPG mode. The detour to each station (round trip by road, [ROAD_FACTOR]) is spread over the km the
 * tank gives: a far LPG station penalizes, but little if the tank lasts 500 km.
 *
 * Gasoline bifuel: in LPG mode the engine runs on LPG only ([primaryConsumptionInLpgMode] = 0). Diesel dual-fuel: LPG
 * replaces only part of the diesel, so the LPG mode costs [lpgConsumption] liters of LPG plus
 * [primaryConsumptionInLpgMode] liters of diesel per 100 km.
 */
fun compareBifuel(
    primaryPrice: Double,
    primaryConsumption: Double,
    primaryDistanceKm: Double,
    primaryRangeKm: Double,
    lpgPrice: Double,
    lpgConsumption: Double,
    lpgDistanceKm: Double,
    lpgRangeKm: Double,
    tripKm: Double,
    primaryConsumptionInLpgMode: Double = 0.0
): BifuelComparison {
    fun cost100(perKm: Double, distance: Double, drivingRange: Double): Double =
        perKm * 100.0 + perKm * distance * 2 * ROAD_FACTOR / max(drivingRange, 1.0) * 100.0

    val primary = cost100(primaryPrice * primaryConsumption / 100.0, primaryDistanceKm, primaryRangeKm)
    val perKmLpgMode = (lpgPrice * lpgConsumption + primaryPrice * primaryConsumptionInLpgMode) / 100.0
    val lpg = cost100(perKmLpgMode, lpgDistanceKm, lpgRangeKm)
    // LPG price at which both modes cost the same (without detours, which depend on the place): the LPG has to pay
    // for the primary fuel it saves.
    val limit = primaryPrice * (primaryConsumption - primaryConsumptionInLpgMode) / lpgConsumption
    return BifuelComparison(
        primaryCost100 = primary,
        lpgCost100 = lpg,
        savings100 = primary - lpg,
        relativeSavings = if (primary > 0) (primary - lpg) / primary else 0.0,
        lpgPriceLimit = limit,
        tripKm = tripKm,
        primaryTripCost = primary * tripKm / 100.0,
        lpgTripCost = lpg * tripKm / 100.0
    )
}
