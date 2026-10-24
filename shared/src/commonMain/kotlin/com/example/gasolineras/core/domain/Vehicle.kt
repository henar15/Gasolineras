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
    /**
     * Gasoline bifuel only: what it burns when running on LPG (10-29 % more liters than on gasoline, see
     * [LPG_TO_GASOLINE_CONSUMPTION_RATIO]).
     */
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

    /** Liters of LPG that fit in the tank: it is only filled up to 80 % ([USABLE_LPG_FILL]) of its nominal capacity. */
    val usableLpgLiters: Double get() = lpgTankLiters * USABLE_LPG_FILL

    /** Consumption (L/100 km) when running on [fuel]: the LPG mode for a car with LPG, the base one otherwise. */
    fun consumptionFor(fuel: FuelType): Double =
        if (fuel == FuelType.LPG && bifuelLpg) lpgL100 else consumptionL100

    val lpgRangeKm: Double get() = usableLpgLiters / lpgL100 * 100.0

    /** Km the base tank gives on the base fuel alone. */
    val primaryRangeKm: Double get() = if (consumptionL100 > 0.0) tankLiters / consumptionL100 * 100.0 else 0.0

    /**
     * Km with both tanks: LPG mode until the LPG runs out (burning meanwhile the share of base fuel that mode still
     * burns, which is all of it for a diesel dual-fuel and none for a gasoline bifuel by default) and then the base
     * fuel that is left. A bifuel falls back to gasoline on its own when the LPG runs out; a dual-fuel cannot run on
     * LPG without diesel, so if the diesel runs out first, that is the limit. A car without LPG has its one tank.
     */
    val totalRangeKm: Double
        get() {
            if (!bifuelLpg) return primaryRangeKm
            val lpgKm = lpgRangeKm
            val baseUsed = lpgKm * baseInLpgModeL100 / 100.0
            return when {
                baseInLpgModeL100 > 0.0 && baseUsed >= tankLiters ->tankLiters / baseInLpgModeL100 * 100.0
                consumptionL100 > 0.0 -> lpgKm + (tankLiters - baseUsed) / consumptionL100 * 100.0
                else -> lpgKm
            }
        }

    /** When switching to gasoline a reasonable LPG consumption is proposed (the user adjusts it afterwards). */
    fun withBaseFuel(fresh: FuelType): Vehicle {
        if (fresh.isDiesel || fresh.isDiesel == baseFuel.isDiesel) return copy(baseFuel = fresh)
        val lpg = ((consumptionL100 * LPG_TO_GASOLINE_CONSUMPTION_RATIO * 2).roundToInt() / 2.0)
            .coerceIn(LPG_CONSUMPTION_RANGE)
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

        /**
         * Share of the LPG tank that can be filled: the automatic stop valve closes at 80 % (UNECE Regulation 67, with
         * a +0/-5 % tolerance, so the real figure is between 75 % and 80 %). It is applied to the nominal capacity of
         * the tank, which is what the spec sheets give.
         */
        const val USABLE_LPG_FILL = 0.8

        /**
         * Liters of LPG that burn on LPG alone per liter of gasoline for the same km, used as the initial proposal
         * when the user switches to gasoline. Published figures: +10-20 % (Repsol), +20 % (Autofacil), +29 % (Dacia
         * Hybrid-G 150: 5.5 on gasoline, 7.1 on LPG). It depends on the engine: the user adjusts it.
         */
        const val LPG_TO_GASOLINE_CONSUMPTION_RATIO = 1.2

        /**
         * Diesel ~36 MJ/L against automotive LPG ~24-26 MJ/L (46 MJ/kg; the density depends on the propane/butane
         * mix and the season), so 1 L of diesel is 1.4-1.5 L of LPG. The LPG figure per liter is not from an official
         * table (see docs/designs/2026-10-22-glp-modelo-design.md, section 3).
         */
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
