package com.example.gasolineras.domain.model

import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

/** Datos del coche del usuario: el ahorro por deposito y el orden "Mejor" dependen de ellos. */
@Serializable
data class Vehicle(
    val tankLiters: Int = 50,
    /** Consumo solo con el combustible principal (gasolina o gasoleo). */
    val consumptionL100: Double = 6.0,
    /** Coche con GLP: activa la calculadora y la autonomia GLP en ruta. */
    val bifuelLpg: Boolean = false,
    /** Combustible principal del coche con GLP: una gasolina (bifuel) o un gasoleo (dual-fuel). */
    val baseFuel: FuelType = FuelType.GASOLINE_95_E5,
    val lpgTankLiters: Int = 40,
    /** Solo gasolina bifuel: lo que gasta yendo solo con GLP (un 15-25 % mas de litros que con gasolina). */
    val lpgConsumptionL100: Double = 7.5,
    /**
     * Solo diesel dual-fuel: parte del gasoleo que sustituye el GLP en modo mixto (0,3 = 30 %). El GLP
     * se inyecta junto al gasoleo; nunca lo sustituye entero.
     */
    val dieselSubstitution: Double = DEFAULT_SUBSTITUTION
) {
    /** Litros que cuesta desviarse 1 km (ida y vuelta). */
    val litersPerKmRoundTrip: Double get() = consumptionL100 / 100.0 * 2

    val isDualFuelDiesel: Boolean get() = baseFuel.isDiesel

    /**
     * GLP cada 100 km en modo GLP. En dual-fuel se deduce del gasoleo que sustituye con la misma
     * energia: 1 L de gasoleo (~36 MJ) equivale a ~1,4 L de GLP (~25,5 MJ).
     */
    val lpgL100: Double
        get() = if (isDualFuelDiesel) consumptionL100 * dieselSubstitution * LPG_LITERS_PER_DIESEL_LITER else lpgConsumptionL100

    /** Combustible principal que sigue gastando en modo GLP: lo que no sustituye el GLP (0 en gasolina). */
    val baseInLpgModeL100: Double
        get() = if (isDualFuelDiesel) consumptionL100 * (1 - dieselSubstitution) else 0.0

    /** Los depositos de GLP solo se llenan hasta el 80 % por seguridad. */
    val lpgRangeKm: Double get() = lpgTankLiters * USABLE_LPG_FILL / lpgL100 * 100.0

    /** Al pasar a gasolina se propone un consumo con GLP razonable (el usuario lo ajusta despues). */
    fun withBaseFuel(fresh: FuelType): Vehicle {
        if (fresh.isDiesel || fresh.isDiesel == baseFuel.isDiesel) return copy(baseFuel = fresh)
        // Solo con GLP se gasta alrededor de un 20 % mas de litros que con gasolina.
        val lpg = ((consumptionL100 * 1.2 * 2).roundToInt() / 2.0).coerceIn(LPG_CONSUMPTION_RANGE)
        return copy(baseFuel = fresh, lpgConsumptionL100 = lpg)
    }

    companion object {
        val TANK_RANGE = 20..90
        val CONSUMPTION_RANGE = 3.0..12.0
        val LPG_TANK_RANGE = 20..100
        val LPG_CONSUMPTION_RANGE = 4.0..16.0
        /** Sustitucion de gasoleo por GLP que se puede elegir (los kits suelen quedarse en un 20-40 %). */
        val SUBSTITUTION_RANGE = 0.10..0.60
        const val DEFAULT_SUBSTITUTION = 0.30
        const val USABLE_LPG_FILL = 0.8

        /** Poder calorifico: gasoleo ~35,9 MJ/L, GLP de automocion ~25,5 MJ/L. */
        const val LPG_LITERS_PER_DIESEL_LITER = 1.4

        /** Combustibles principales posibles en un coche con GLP. */
        val BASE_LPG_FUELS = listOf(
            FuelType.GASOLINE_95_E5,
            FuelType.GASOLINE_95_E10,
            FuelType.GASOLINE_98_E5,
            FuelType.DIESEL_A,
            FuelType.DIESEL_PREMIUM
        )
    }
}
