package com.example.gasolineras.core.domain

import com.example.gasolineras.core.utils.distanceKm
import kotlin.math.abs

/** La distancia en línea recta se queda corta frente a la de carretera (un 25-40 % en ciudad). */
const val ROAD_FACTOR = 1.3
/** Sin historial, se supone que se echa algo menos que el depósito entero. */
const val TYPICAL_TANK_FRACTION = 0.7
/** Por debajo de esto la diferencia es ruido y no se muestra. */
const val VISIBLE_SAVINGS_THRESHOLD_EUR = 0.10

/** Media de litros de los repostajes registrados (2 o más); si no hay suficientes, el 70 % del depósito. */
fun typicalLiters(refuels: List<Refuel>, tank: Int): Double =
    if (refuels.size >= 2) refuels.map { it.liters }.average() else tank * TYPICAL_TANK_FRACTION

/** Lo que cuesta repostar [litros] allí, incluido el combustible gastado en ir y volver por carretera. */
fun realCost(price: Double, distanceKm: Double, liters: Double, consumptionL100: Double): Double =
    price * liters + price * consumptionL100 / 100.0 * distanceKm * 2 * ROAD_FACTOR

/** Ahorro (positivo) o sobrecoste (negativo) frente a [referencia]; null si no llega a 10 céntimos. */
fun savingsVersus(reference: Double, cost: Double): Double? =
    (reference - cost).takeIf { abs(it) >= VISIBLE_SAVINGS_THRESHOLD_EUR - 1e-9 }
