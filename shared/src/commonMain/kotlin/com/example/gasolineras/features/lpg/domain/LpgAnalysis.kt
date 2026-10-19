package com.example.gasolineras.features.lpg.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.utils.distanceKm
import kotlin.math.abs
import kotlin.math.ceil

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
    /** L of base fuel per 100 km in LPG mode: zero for a gasoline bifuel, the diesel left in a dual-fuel's mixed mode. */
    val primaryInLpgMode: Double,
    /** At least one of them was measured from the refuels instead of taken from the car data. */
    val fromRefuels: Boolean,
    /** The refuels measure at least one consumption, so the user can switch to it. */
    val realAvailable: Boolean
)

/**
 * With [useReal], the consumptions measured between full refuels replace the car data. A dual-fuel runs in mixed mode:
 * the diesel and LPG of its refuels are those of the mixed mode, and the diesel-only consumption always comes from the
 * car data.
 */
fun lpgConsumptions(vehicle: Vehicle, refuels: List<Refuel>, useReal: Boolean): LpgConsumptions {
    val base = realConsumption(refuels, vehicle.baseFuel)?.l100
    val lpg = realConsumption(refuels, FuelType.LPG)?.l100
    val realAvailable = base != null || lpg != null
    val real = useReal && realAvailable
    return if (vehicle.isDualFuelDiesel) {
        LpgConsumptions(
            primary = vehicle.consumptionL100,
            lpg = lpg.takeIf { real } ?: vehicle.lpgL100,
            primaryInLpgMode = base.takeIf { real } ?: vehicle.baseInLpgModeL100,
            fromRefuels = real,
            realAvailable = realAvailable
        )
    } else {
        LpgConsumptions(
            primary = base.takeIf { real } ?: vehicle.consumptionL100,
            lpg = lpg.takeIf { real } ?: vehicle.lpgL100,
            primaryInLpgMode = 0.0,
            fromRefuels = real,
            realAvailable = realAvailable
        )
    }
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
        val tripKm: Int
    ) : LpgAnalysis {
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
    val lpgLiters = vehicle.lpgTankLiters * Vehicle.USABLE_LPG_FILL
    val bestPrimary = bestOption(options.primary, vehicle.tankLiters.toDouble(), consumptions.primary)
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
    return LpgAnalysis.Ready(consumptions, bestPrimary, bestLpg, comparison, lpgRangeKm, tripKm)
}
