package com.example.gasolineras.features.stationdetail.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import kotlin.math.roundToInt

/** How much cheaper a litre of LPG is than a litre of the car's [base] gasoline at the same station. */
data class LpgVersusBase(val base: FuelType, val cheaperBy: Double, val percent: Int)

/**
 * For a bifuel, what LPG saves per litre against its own gasoline at this station: the comparison that matters at the
 * pump (the ratio in the same station cancels the zone). Null for a car without LPG or a station without both.
 */
fun lpgVersusBase(prices: Map<FuelType, Double>, vehicle: Vehicle): LpgVersusBase? {
    val lpg = prices[FuelType.LPG]
    val base = prices[vehicle.baseFuel]
    if (!vehicle.bifuelLpg || lpg == null || base == null) return null
    val cheaperBy = ((base - lpg) * THOUSANDTHS).roundToInt() / THOUSANDTHS
    return LpgVersusBase(vehicle.baseFuel, cheaperBy, ((1 - lpg / base) * PERCENT).roundToInt())
}

private const val THOUSANDTHS = 1000.0
private const val PERCENT = 100
