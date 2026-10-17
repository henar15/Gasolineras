package com.example.gasolineras.domain.model

import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

/** Datos del coche del usuario: el ahorro por deposito y el orden "Equilibrada" dependen de ellos. */
@Serializable
data class Vehiculo(
    val litrosDeposito: Int = 50,
    /** Consumo solo con el combustible principal (gasolina o gasoleo). */
    val consumoL100: Double = 6.0,
    /** Coche con GLP: activa la calculadora y la autonomia GLP en ruta. */
    val bifuelGlp: Boolean = false,
    /** Combustible principal del coche con GLP: una gasolina (bifuel) o un gasoleo (dual-fuel). */
    val combustibleBase: Combustible = Combustible.GASOLINA_95_E5,
    val litrosDepositoGlp: Int = 40,
    /** Solo gasolina bifuel: lo que gasta yendo solo con GLP (un 15-25 % mas de litros que con gasolina). */
    val consumoGlpL100: Double = 7.5,
    /**
     * Solo diesel dual-fuel: parte del gasoleo que sustituye el GLP en modo mixto (0,3 = 30 %). El GLP
     * se inyecta junto al gasoleo; nunca lo sustituye entero.
     */
    val sustitucionDiesel: Double = SUSTITUCION_POR_DEFECTO
) {
    /** Litros que cuesta desviarse 1 km (ida y vuelta). */
    val litrosPorKmIdaVuelta: Double get() = consumoL100 / 100.0 * 2

    val esDualFuelDiesel: Boolean get() = combustibleBase.esDiesel

    /**
     * GLP cada 100 km en modo GLP. En dual-fuel se deduce del gasoleo que sustituye con la misma
     * energia: 1 L de gasoleo (~36 MJ) equivale a ~1,4 L de GLP (~25,5 MJ).
     */
    val glpL100: Double
        get() = if (esDualFuelDiesel) consumoL100 * sustitucionDiesel * LITROS_GLP_POR_LITRO_GASOLEO else consumoGlpL100

    /** Combustible principal que sigue gastando en modo GLP: lo que no sustituye el GLP (0 en gasolina). */
    val baseEnModoGlpL100: Double
        get() = if (esDualFuelDiesel) consumoL100 * (1 - sustitucionDiesel) else 0.0

    /** Los depositos de GLP solo se llenan hasta el 80 % por seguridad. */
    val autonomiaGlpKm: Double get() = litrosDepositoGlp * LLENADO_UTIL_GLP / glpL100 * 100.0

    /** Al pasar a gasolina se propone un consumo con GLP razonable (el usuario lo ajusta despues). */
    fun conCombustibleBase(nuevo: Combustible): Vehiculo {
        if (nuevo.esDiesel || nuevo.esDiesel == combustibleBase.esDiesel) return copy(combustibleBase = nuevo)
        // Solo con GLP se gasta alrededor de un 20 % mas de litros que con gasolina.
        val glp = ((consumoL100 * 1.2 * 2).roundToInt() / 2.0).coerceIn(RANGO_CONSUMO_GLP)
        return copy(combustibleBase = nuevo, consumoGlpL100 = glp)
    }

    companion object {
        val RANGO_DEPOSITO = 20..90
        val RANGO_CONSUMO = 3.0..12.0
        val RANGO_DEPOSITO_GLP = 20..100
        val RANGO_CONSUMO_GLP = 4.0..16.0
        /** Sustitucion de gasoleo por GLP que se puede elegir (los kits suelen quedarse en un 20-40 %). */
        val RANGO_SUSTITUCION = 0.10..0.60
        const val SUSTITUCION_POR_DEFECTO = 0.30
        const val LLENADO_UTIL_GLP = 0.8

        /** Poder calorifico: gasoleo ~35,9 MJ/L, GLP de automocion ~25,5 MJ/L. */
        const val LITROS_GLP_POR_LITRO_GASOLEO = 1.4

        /** Combustibles principales posibles en un coche con GLP. */
        val COMBUSTIBLES_BASE_GLP = listOf(
            Combustible.GASOLINA_95_E5,
            Combustible.GASOLINA_95_E10,
            Combustible.GASOLINA_98_E5,
            Combustible.GASOLEO_A,
            Combustible.GASOLEO_PREMIUM
        )
    }
}
