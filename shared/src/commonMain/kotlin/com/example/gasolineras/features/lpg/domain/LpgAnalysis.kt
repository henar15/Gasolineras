package com.example.gasolineras.features.lpg.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.fillLitersFor
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

/** Differences below this many euros per 100 km are a tie. */
const val TIE_EUROS_100 = 0.10

/** Differences below this many euros on a trip count as "about the same". */
private const val TIE_TRIP_EUROS = 0.05

/** A trip needs LPG stops when it exceeds this share of the LPG range (the tank is never emptied). */
private const val USABLE_RANGE_SHARE = 0.9

/** The stations around that sell the car's base fuel and LPG, each list from the nearest to the farthest. */
data class LpgOptions(val primary: List<RefuelOption>, val lpg: List<RefuelOption>) {
    val isEmpty: Boolean get() = primary.isEmpty() && lpg.isEmpty()

    companion object {
        val EMPTY = LpgOptions(emptyList(), emptyList())
    }
}

fun lpgOptions(stations: List<Station>, position: GeoCoordinate, radiusKm: Double, primaryFuel: FuelType): LpgOptions =
    LpgOptions(
        primary = optionsFor(stations, position, radiusKm, primaryFuel),
        lpg = optionsFor(stations, position, radiusKm, FuelType.LPG)
    )

private fun optionsFor(
    stations: List<Station>,
    position: GeoCoordinate,
    radiusKm: Double,
    fuel: FuelType
): List<RefuelOption> = stations.mapNotNull { station ->
    val price = station.prices[fuel]
    val lat = station.latitude
    val lon = station.longitude
    if (price == null || lat == null || lon == null) return@mapNotNull null
    val km = distanceKm(position.lat, position.lon, lat, lon)
    if (km > radiusKm) null else RefuelOption(station, price, km)
}.sortedBy { it.distanceKm }

/** The consumptions the comparison is made with, and where they come from. */
data class LpgConsumptions(
    /** L/100 km running only on the base fuel. */
    val primary: Double,
    /** L of LPG per 100 km in LPG mode. */
    val lpg: Double,
    /**
     * L of base fuel per 100 km in LPG mode: the diesel left in a dual-fuel's mixed mode, the gasoline of the cold
     * starts in a gasoline bifuel (zero unless the refuels measure it).
     */
    val primaryInLpgMode: Double,
    /** At least one of them was measured from the refuels instead of taken from the car data. */
    val fromRefuels: Boolean,
    /** The refuels measure at least one consumption, so the user can switch to it. */
    val realAvailable: Boolean
)

/**
 * With [useReal], the consumptions measured between full refuels replace the car data.
 *
 * A car with LPG is almost always driven in LPG mode, so what its refuels measure is that mode averaged over all the
 * km: the liters of LPG per 100 km and the liters of base fuel per 100 km that are still burned in it (diesel left in
 * a dual-fuel's mixed mode, gasoline of the cold starts in a gasoline bifuel). The consumption on the base fuel alone
 * is never measured by them, so it always comes from the car data: taking it from the base fuel refuels would compare
 * the LPG mode against a few warm-up liters spread over every km. See `docs/designs/2026-10-22-glp-modelo-design.md`.
 */
fun lpgConsumptions(vehicle: Vehicle, refuels: List<Refuel>, useReal: Boolean): LpgConsumptions {
    val base = realConsumption(refuels, vehicle.baseFuel)?.l100
    val lpg = realConsumption(refuels, FuelType.LPG)?.l100
    val realAvailable = base != null || lpg != null
    val real = useReal && realAvailable
    return LpgConsumptions(
        primary = vehicle.consumptionL100,
        lpg = lpg.takeIf { real } ?: vehicle.lpgL100,
        primaryInLpgMode = base.takeIf { real } ?: vehicle.baseInLpgModeL100,
        fromRefuels = real,
        realAvailable = realAvailable
    )
}

enum class TripOutcome { SAME, LPG_SAVES, PRIMARY_SAVES }

sealed interface LpgAnalysis {
    /** There is nothing to compare: no LPG station ([lpgMissing]) or no station of the base fuel around. */
    data class NoStations(val lpgMissing: Boolean) : LpgAnalysis

    data class Ready(
        val consumptions: LpgConsumptions,
        val bestPrimary: RefuelOption,
        val bestLpg: RefuelOption,
        val comparison: BifuelComparison,
        val lpgRangeKm: Double,
        val tripKm: Int,
        /**
         * What the trip costs if the LPG runs out on the way and the car finishes on the base fuel, instead of
         * stopping for more LPG: the km that the usable range covers in LPG mode and the rest on the base fuel.
         */
        val tripCostFallingBack: Double = comparison.lpgTripCost
    ) : LpgAnalysis {
        /** Positive = falling back to the base fuel still comes out cheaper than the base fuel all the way. */
        val tripSavingsFallingBack: Double get() = comparison.primaryTripCost - tripCostFallingBack

        val tie: Boolean get() = abs(comparison.savings100) < TIE_EUROS_100
        val lpgWins: Boolean get() = !tie && comparison.worthIt == BifuelFuel.LPG
        val primaryWins: Boolean get() = !tie && comparison.worthIt == BifuelFuel.PRIMARY

        val tripOutcome: TripOutcome
            get() = when {
                abs(comparison.tripSavings) < TIE_TRIP_EUROS -> TripOutcome.SAME
                comparison.tripSavings > 0 -> TripOutcome.LPG_SAVES
                else -> TripOutcome.PRIMARY_SAVES
            }

        /** LPG stops needed on the trip, or null if one tank is enough. */
        val extraLpgStops: Int?
            get() = if (tripKm > lpgRangeKm * USABLE_RANGE_SHARE) {
                ceil(tripKm / (lpgRangeKm * USABLE_RANGE_SHARE)).toInt() - 1
            } else {
                null
            }
    }
}

/** Picks the best station of each fuel counting the detour, and compares running on the base fuel with LPG mode. */
fun lpgAnalysis(vehicle: Vehicle, consumptions: LpgConsumptions, options: LpgOptions, tripKm: Int): LpgAnalysis {
    val lpgLiters = vehicle.usableLpgLiters
    val primaryLiters = vehicle.fillLitersFor(vehicle.baseFuel).toDouble()
    val bestPrimary = bestOption(options.primary, primaryLiters, consumptions.primary)
    val bestLpg = bestOption(options.lpg, lpgLiters, consumptions.lpg)
    if (bestPrimary == null || bestLpg == null) return LpgAnalysis.NoStations(lpgMissing = bestLpg == null)

    val lpgRangeKm = lpgLiters / consumptions.lpg * 100.0
    val comparison = compareBifuel(
        primaryPrice = bestPrimary.price,
        primaryConsumption = consumptions.primary,
        primaryDistanceKm = bestPrimary.distanceKm ?: 0.0,
        primaryRangeKm = vehicle.tankLiters / consumptions.primary * 100.0,
        lpgPrice = bestLpg.price,
        lpgConsumption = consumptions.lpg,
        lpgDistanceKm = bestLpg.distanceKm ?: 0.0,
        lpgRangeKm = lpgRangeKm,
        tripKm = tripKm.toDouble(),
        primaryConsumptionInLpgMode = consumptions.primaryInLpgMode
    )
    // The usable share of the range, like the stops: the tank is never emptied.
    val lpgKm = min(tripKm.toDouble(), lpgRangeKm * USABLE_RANGE_SHARE)
    val fallingBack = (comparison.lpgCost100 * lpgKm + comparison.primaryCost100 * (tripKm - lpgKm)) / 100.0
    return LpgAnalysis.Ready(consumptions, bestPrimary, bestLpg, comparison, lpgRangeKm, tripKm, fallingBack)
}
