package com.example.gasolineras.domain.util

import com.example.gasolineras.domain.model.Repostaje
import kotlin.math.abs

/** La distancia en línea recta se queda corta frente a la de carretera (un 25-40 % en ciudad). */
const val FACTOR_CARRETERA = 1.3
/** Sin historial, se supone que se echa algo menos que el depósito entero. */
const val FRACCION_DEPOSITO_TIPICA = 0.7
/** Por debajo de esto la diferencia es ruido y no se muestra. */
const val UMBRAL_AHORRO_VISIBLE_EUR = 0.10

/** Media de litros de los repostajes registrados (2 o más); si no hay suficientes, el 70 % del depósito. */
fun litrosTipicos(repostajes: List<Repostaje>, deposito: Int): Double =
    if (repostajes.size >= 2) repostajes.map { it.litros }.average() else deposito * FRACCION_DEPOSITO_TIPICA

/** Lo que cuesta repostar [litros] allí, incluido el combustible gastado en ir y volver por carretera. */
fun costeReal(precio: Double, distanciaKm: Double, litros: Double, consumoL100: Double): Double =
    precio * litros + precio * consumoL100 / 100.0 * distanciaKm * 2 * FACTOR_CARRETERA

/** Ahorro (positivo) o sobrecoste (negativo) frente a [referencia]; null si no llega a 10 céntimos. */
fun ahorroFrente(referencia: Double, coste: Double): Double? =
    (referencia - coste).takeIf { abs(it) >= UMBRAL_AHORRO_VISIBLE_EUR - 1e-9 }
