package com.example.gasolineras.core.domain

import kotlin.math.roundToInt

/**
 * Scale of the maximum price slider for one fuel, in the unit of its price (price unit). The top of the scale
 * ([max]) means "no limit".
 */
data class MaxPriceScale(val min: Double, val max: Double, val step: Double) {
    /** Intermediate stops between [min] and [max], as a slider counts them. */
    val steps: Int get() = ((max - min) / step).roundToInt() - 1

    /** The limit for a slider position: null at the top of the scale, otherwise rounded to cents. */
    fun limitAt(position: Double): Double? =
        if (position >= max - step / 2) null else (position * CENTS_PER_EURO).roundToInt() / CENTS_PER_EURO
}

private const val CENTS_PER_EURO = 100.0

private val DEFAULT_SCALE = MaxPriceScale(min = 1.0, max = 2.5, step = 0.05)
private val LOW_LITER_SCALE = MaxPriceScale(min = 0.5, max = 1.5, step = 0.05)
private val GAS_SCALE = MaxPriceScale(min = 1.0, max = 3.0, step = 0.05)
private val HYDROGEN_SCALE = MaxPriceScale(min = 5.0, max = 30.0, step = 0.5)

/**
 * Scale of the maximum price for this fuel. LPG goes from 0.78 to 1.29 EUR/L and natural gas averages 1.83-1.95 EUR/kg
 * (Ministry data of 2026-10-22, docs/designs/2026-10-22-glp-evaluacion.md); hydrogen is sold at 9.90 and 25.00 EUR/kg.
 * ASSUMPTION: AdBlue (below 1 EUR/L) and biogas (like natural gas) have no data.
 */
val FuelType.maxPriceScale: MaxPriceScale
    get() = when (this) {
        FuelType.LPG, FuelType.ADBLUE -> LOW_LITER_SCALE
        FuelType.CNG, FuelType.LNG, FuelType.BIOGAS_CNG, FuelType.BIOGAS_LNG -> GAS_SCALE
        FuelType.HYDROGEN -> HYDROGEN_SCALE
        else -> DEFAULT_SCALE
    }

/**
 * Changes the fuel; the maximum price is kept only if [fresh] shares the scale (and so the unit and the price range)
 * of the current fuel: 1.60 EUR/L of gasoline means nothing for natural gas (EUR/kg) or LPG.
 */
fun Filters.withFuel(fresh: FuelType): Filters =
    copy(fuel = fresh, maxPrice = maxPrice?.takeIf { fresh.maxPriceScale == fuel.maxPriceScale })
