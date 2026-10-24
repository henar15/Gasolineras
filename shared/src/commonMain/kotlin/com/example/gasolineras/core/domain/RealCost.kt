package com.example.gasolineras.core.domain

import com.example.gasolineras.core.utils.distanceKm
import kotlin.math.abs

/** The straight-line distance falls short of the road distance (25-40 % in cities). */
const val ROAD_FACTOR = 1.3
/** Without history, it is assumed that a bit less than the whole tank is poured in. */
const val TYPICAL_TANK_FRACTION = 0.7
/** Below this the difference is noise and is not shown. */
const val VISIBLE_SAVINGS_THRESHOLD_EUR = 0.10

/**
 * Average liters of the recorded refuels of the same tank as [fuel] (2 or more); if there are not enough, 70 % of what
 * [vehicle] fills with [fuel]. A car with LPG has two tanks: with LPG only the LPG refuels count, with any other fuel
 * only the ones that are not LPG. Without LPG, all of them count.
 */
fun typicalLiters(refuels: List<Refuel>, fuel: FuelType, vehicle: Vehicle): Double {
    val sameTank = if (vehicle.bifuelLpg) {
        refuels.filter { (it.fuel == FuelType.LPG) == (fuel == FuelType.LPG) }
    } else {
        refuels
    }
    return if (sameTank.size >= 2) {
        sameTank.map { it.liters }.average()
    } else {
        vehicle.fillLitersFor(fuel) * TYPICAL_TANK_FRACTION
    }
}

/** What it costs to refuel [liters] there, including the fuel spent going and coming back by road. */
fun realCost(price: Double, distanceKm: Double, liters: Double, consumptionL100: Double): Double =
    price * liters + price * consumptionL100 / 100.0 * distanceKm * 2 * ROAD_FACTOR

/** Savings (positive) or extra cost (negative) against [reference]; null if it does not reach 10 cents. */
fun savingsVersus(reference: Double, cost: Double): Double? =
    (reference - cost).takeIf { abs(it) >= VISIBLE_SAVINGS_THRESHOLD_EUR - 1e-9 }
