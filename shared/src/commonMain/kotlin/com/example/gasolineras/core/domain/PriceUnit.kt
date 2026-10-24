package com.example.gasolineras.core.domain

import kotlin.math.roundToInt

/** Unit in which the Ministry publishes the price of a fuel. */
enum class PriceUnit { PER_LITER, PER_KILOGRAM }

/**
 * Unit of the published price.
 *
 * Source: Orden ITC/2308/2007, anexo I (GNC, GNL and hydrogen are priced in EUR/kg; the rest in EUR/L).
 * ASSUMPTION: the annex does not name biogas (compressed and liquefied), methanol or ammonia; biogas is
 * treated as EUR/kg (like natural gas) and methanol and ammonia as EUR/L.
 */
val FuelType.priceUnit: PriceUnit
    get() = when (this) {
        FuelType.GASOLINE_95_E5,
        FuelType.GASOLINE_95_E10,
        FuelType.GASOLINE_95_E5_PREMIUM,
        FuelType.GASOLINE_95_E25,
        FuelType.GASOLINE_95_E85,
        FuelType.GASOLINE_98_E5,
        FuelType.GASOLINE_98_E10,
        FuelType.RENEWABLE_GASOLINE,
        FuelType.DIESEL_A,
        FuelType.DIESEL_PREMIUM,
        FuelType.DIESEL_B,
        FuelType.RENEWABLE_DIESEL,
        FuelType.BIODIESEL,
        FuelType.LPG,
        FuelType.BIOETHANOL,
        FuelType.METHANOL,
        FuelType.AMMONIA,
        FuelType.ADBLUE -> PriceUnit.PER_LITER

        FuelType.CNG,
        FuelType.LNG,
        FuelType.BIOGAS_CNG,
        FuelType.BIOGAS_LNG,
        FuelType.HYDROGEN -> PriceUnit.PER_KILOGRAM
    }

/** True when the price is per liter, so a tank of liters can be multiplied by it. */
val FuelType.isSoldByLiter: Boolean
    get() = priceUnit == PriceUnit.PER_LITER

/** Liters to fill for a tank of [tankLiters]: the tank for fuels sold by the liter, 0 for those sold by the kilo. */
fun FuelType.fillLiters(tankLiters: Int): Int = if (isSoldByLiter) tankLiters else 0

/**
 * Liters this vehicle fills with [fuel]: 0 when the fuel is priced per kilogram, the usable liters of the LPG tank for
 * LPG in a car with LPG, and the tank otherwise.
 */
fun Vehicle.fillLitersFor(fuel: FuelType): Int =
    if (fuel == FuelType.LPG && bifuelLpg) usableLpgLiters.roundToInt() else fuel.fillLiters(tankLiters)
