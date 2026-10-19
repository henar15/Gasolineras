package com.example.gasolineras.features.lpg.domain

import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.utils.distanceKm
import kotlin.math.max

/** Una gasolinera candidata para repostar un combustible concreto. */
data class RefuelOption(
    val station: Station,
    val price: Double,
    /** null si no se conoce la ubicacion. */
    val distanceKm: Double?
)

/**
 * La que sale mas barata llenando [litros] y contando el desvio de ida y vuelta, igual que el orden
 * "Mejor" de la lista. Una gasolinera barata a 20 km puede no compensar frente a una cercana.
 */
fun bestOption(options: List<RefuelOption>, liters: Double, consumptionL100: Double): RefuelOption? =
    options.minByOrNull { fillUpCost(it, liters, consumptionL100) }

fun fillUpCost(option: RefuelOption, liters: Double, consumptionL100: Double): Double =
    option.price * (liters + consumptionL100 / 100.0 * 2 * (option.distanceKm ?: 0.0))

data class BifuelComparison(
    /** Euros cada 100 km, incluido el desvio para repostar repartido entre lo que dura el deposito. */
    val primaryCost100: Double,
    val lpgCost100: Double,
    /** Positivo = el modo GLP sale mas barato. */
    val savings100: Double,
    /** Ahorro respecto a ir solo con el combustible principal, de 0 a 1 (negativo si el GLP sale mas caro). */
    val relativeSavings: Double,
    /** Por encima de este precio del GLP deja de compensar (con el precio de hoy del principal). */
    val lpgPriceLimit: Double,
    val tripKm: Double,
    val primaryTripCost: Double,
    val lpgTripCost: Double
) {
    val worthIt: BifuelFuel get() = if (savings100 > 0) BifuelFuel.LPG else BifuelFuel.PRIMARY
    val tripSavings: Double get() = primaryTripCost - lpgTripCost
}

/** PRINCIPAL = gasolina o gasoleo (segun el coche). */
enum class BifuelFuel { PRIMARY, LPG }

/**
 * Compara ir solo con el combustible principal o en modo GLP. El desvio hasta cada gasolinera (ida y
 * vuelta) se reparte entre los km que da el deposito: una GLP lejana penaliza, pero poco si el
 * deposito da para 500 km.
 *
 * Gasolina bifuel: en modo GLP el motor va solo con GLP ([consumoPrincipalEnModoGlp] = 0).
 * Diesel dual-fuel: el GLP sustituye solo una parte del gasoleo, asi que el modo GLP cuesta
 * [consumoGlp] litros de GLP mas [consumoPrincipalEnModoGlp] litros de gasoleo cada 100 km.
 */
fun compareBifuel(
    primaryPrice: Double,
    primaryConsumption: Double,
    primaryDistanceKm: Double,
    primaryRangeKm: Double,
    lpgPrice: Double,
    lpgConsumption: Double,
    lpgDistanceKm: Double,
    lpgRangeKm: Double,
    tripKm: Double,
    primaryConsumptionInLpgMode: Double = 0.0
): BifuelComparison {
    fun cost100(perKm: Double, distance: Double, drivingRange: Double): Double =
        perKm * 100.0 + perKm * distance * 2 / max(drivingRange, 1.0) * 100.0

    val primary = cost100(primaryPrice * primaryConsumption / 100.0, primaryDistanceKm, primaryRangeKm)
    val perKmLpgMode = (lpgPrice * lpgConsumption + primaryPrice * primaryConsumptionInLpgMode) / 100.0
    val lpg = cost100(perKmLpgMode, lpgDistanceKm, lpgRangeKm)
    // Precio del GLP con el que ambos modos cuestan lo mismo (sin desvios, que dependen del lugar): el
    // GLP tiene que pagar el combustible principal que ahorra.
    val limit = primaryPrice * (primaryConsumption - primaryConsumptionInLpgMode) / lpgConsumption
    return BifuelComparison(
        primaryCost100 = primary,
        lpgCost100 = lpg,
        savings100 = primary - lpg,
        relativeSavings = if (primary > 0) (primary - lpg) / primary else 0.0,
        lpgPriceLimit = limit,
        tripKm = tripKm,
        primaryTripCost = primary * tripKm / 100.0,
        lpgTripCost = lpg * tripKm / 100.0
    )
}
