package com.example.gasolineras.core.domain

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** The user's car data: savings per tank and the "Best" order depend on it. */
@Serializable
data class Vehicle(
    val tankLiters: Int = 50,
    /** Consumption with the primary fuel only (gasoline or diesel). */
    val consumptionL100: Double = 6.0,
    /** Car with LPG: enables the calculator and the LPG range on a route. */
    val bifuelLpg: Boolean = false,
    /** Primary fuel of the LPG car: a gasoline (bifuel) or a diesel (dual-fuel). */
    val baseFuel: FuelType = FuelType.GASOLINE_95_E5,
    val lpgTankLiters: Int = 40,
    /** Gasoline bifuel only: what it burns when running on LPG only (15-25 % more liters than on gasoline). */
    val lpgConsumptionL100: Double = 7.5,
    /**
     * Diesel dual-fuel only: share of the diesel that LPG replaces in mixed mode (0.3 = 30 %). LPG is injected
     * together with the diesel; it never replaces it entirely.
     */
    val dieselSubstitution: Double = DEFAULT_SUBSTITUTION
) {
    /** Liters it costs to detour 1 km (round trip). */
    val litersPerKmRoundTrip: Double get() = consumptionL100 / 100.0 * 2

    val isDualFuelDiesel: Boolean get() = baseFuel.isDiesel

    /**
     * LPG per 100 km in LPG mode. In dual-fuel it is deduced from the diesel it replaces with the same energy: 1 L of
     * diesel (~36 MJ) is equivalent to ~1.4 L of LPG (~25.5 MJ).
     */
    val lpgL100: Double
        get() = if (isDualFuelDiesel) consumptionL100 * dieselSubstitution * LPG_LITERS_PER_DIESEL_LITER else lpgConsumptionL100

    /** Primary fuel that is still burned in LPG mode: what LPG does not replace (0 for gasoline). */
    val baseInLpgModeL100: Double
        get() = if (isDualFuelDiesel) consumptionL100 * (1 - dieselSubstitution) else 0.0

    /** LPG tanks are only filled up to 80 % for safety. */
    val lpgRangeKm: Double get() = lpgTankLiters * USABLE_LPG_FILL / lpgL100 * 100.0

    /** When switching to gasoline a reasonable LPG consumption is proposed (the user adjusts it afterwards). */
    fun withBaseFuel(fresh: FuelType): Vehicle {
        if (fresh.isDiesel || fresh.isDiesel == baseFuel.isDiesel) return copy(baseFuel = fresh)
        // On LPG alone about 20 % more liters are burned than on gasoline.
        val lpg = ((consumptionL100 * 1.2 * 2).roundToInt() / 2.0).coerceIn(LPG_CONSUMPTION_RANGE)
        return copy(baseFuel = fresh, lpgConsumptionL100 = lpg)
    }

    companion object {
        val TANK_RANGE = 20..90
        val CONSUMPTION_RANGE = 3.0..12.0
        val LPG_TANK_RANGE = 20..100
        val LPG_CONSUMPTION_RANGE = 4.0..16.0
        /** Diesel replacement by LPG that can be chosen (kits usually end up at 20-40 %). */
        val SUBSTITUTION_RANGE = 0.10..0.60
        const val DEFAULT_SUBSTITUTION = 0.30
        const val USABLE_LPG_FILL = 0.8

        /** Calorific value: diesel ~35.9 MJ/L, automotive LPG ~25.5 MJ/L. */
        const val LPG_LITERS_PER_DIESEL_LITER = 1.4

        /** Possible primary fuels in an LPG car. */
        val BASE_LPG_FUELS = listOf(
            FuelType.GASOLINE_95_E5,
            FuelType.GASOLINE_95_E10,
            FuelType.GASOLINE_98_E5,
            FuelType.DIESEL_A,
            FuelType.DIESEL_PREMIUM
        )
    }
}
