package com.example.gasolineras.core.domain

import kotlinx.serialization.Serializable

/** The user's car data: savings per tank and the "Best" order depend on it. */
@Serializable
data class Vehicle(
    val tankLiters: Int = 50,
    /** Consumption with the primary fuel only (gasoline or diesel). */
    val consumptionL100: Double = 6.0,
    /** Car with LPG: enables the calculator and the LPG range on a route. */
    val bifuelLpg: Boolean = false,
    /** Primary fuel of the LPG car: always a gasoline (see [BASE_LPG_FUELS]). */
    val baseFuel: FuelType = FuelType.GASOLINE_95_E5,
    val lpgTankLiters: Int = 40,
    /**
     * Gasoline bifuel only: what it burns when running on LPG (10-29 % more liters than on gasoline, see
     * [LPG_TO_GASOLINE_CONSUMPTION_RATIO]).
     */
    val lpgConsumptionL100: Double = 7.5
) {
    /** Liters it costs to detour 1 km (round trip). */
    val litersPerKmRoundTrip: Double get() = consumptionL100 / 100.0 * 2

    /** LPG per 100 km in LPG mode. */
    val lpgL100: Double get() = lpgConsumptionL100

    /** Gasoline that is still burned in LPG mode (0: the engine runs on LPG only). */
    val baseInLpgModeL100: Double get() = 0.0

    /** Liters of LPG that fit in the tank: it is only filled up to 80 % ([USABLE_LPG_FILL]) of its nominal capacity. */
    val usableLpgLiters: Double get() = lpgTankLiters * USABLE_LPG_FILL

    /** Consumption (L/100 km) when running on [fuel]: the LPG mode for a car with LPG, the base one otherwise. */
    fun consumptionFor(fuel: FuelType): Double =
        if (fuel == FuelType.LPG && bifuelLpg) lpgL100 else consumptionL100

    val lpgRangeKm: Double get() = usableLpgLiters / lpgL100 * 100.0

    /** Km the base tank gives on the base fuel alone. */
    val primaryRangeKm: Double get() = if (consumptionL100 > 0.0) tankLiters / consumptionL100 * 100.0 else 0.0

    /**
     * Km with both tanks: LPG mode until the LPG runs out (burning meanwhile the share of gasoline that mode still
     * burns, none by default) and then the gasoline that is left. A bifuel falls back to gasoline on its own when the
     * LPG runs out. A car without LPG has its one tank.
     */
    val totalRangeKm: Double
        get() {
            if (!bifuelLpg) return primaryRangeKm
            val lpgKm = lpgRangeKm
            val baseUsed = lpgKm * baseInLpgModeL100 / 100.0
            return if (consumptionL100 > 0.0) lpgKm + (tankLiters - baseUsed) / consumptionL100 * 100.0 else lpgKm
        }

    /** Changes the base fuel (the LPG consumption is not touched: the user adjusts it). */
    fun withBaseFuel(fresh: FuelType): Vehicle = copy(baseFuel = fresh)

    /** Switches the LPG on or off. A bifuel only admits a gasoline, so a diesel car moves to [FuelType.GASOLINE_95_E5]. */
    fun withBifuel(enabled: Boolean): Vehicle =
        if (enabled && baseFuel.isDiesel) copy(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5)
        else copy(bifuelLpg = enabled)

    companion object {
        val TANK_RANGE = 20..90
        val CONSUMPTION_RANGE = 3.0..12.0
        val LPG_TANK_RANGE = 20..100
        val LPG_CONSUMPTION_RANGE = 4.0..16.0

        /**
         * Share of the LPG tank that can be filled: the automatic stop valve closes at 80 % (UNECE Regulation 67, with
         * a +0/-5 % tolerance, so the real figure is between 75 % and 80 %). It is applied to the nominal capacity of
         * the tank, which is what the spec sheets give.
         */
        const val USABLE_LPG_FILL = 0.8

        /**
         * Liters of LPG that burn on LPG alone per liter of gasoline for the same km. Published figures: +10-20 % (Repsol), +20 % (Autofacil), +29 % (Dacia
         * Hybrid-G 150: 5.5 on gasoline, 7.1 on LPG). It depends on the engine: the user adjusts it.
         */
        const val LPG_TO_GASOLINE_CONSUMPTION_RATIO = 1.2

        /** Possible primary fuels in an LPG car. */
        val BASE_LPG_FUELS = listOf(
            FuelType.GASOLINE_95_E5,
            FuelType.GASOLINE_95_E10,
            FuelType.GASOLINE_98_E5
        )
    }
}
