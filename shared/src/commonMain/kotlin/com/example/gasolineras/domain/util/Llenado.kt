package com.example.gasolineras.domain.util

/** Lo que cuesta llenar un depósito de [litros] vacío; null si no hay depósito configurado. */
fun tankCost(price: Double, liters: Int): Double? = if (liters <= 0) null else price * liters

/** Umbral para que el ahorro frente a la media se note (por debajo es ruido de redondeo). */
const val MIN_VISIBLE_SAVINGS = 0.03

/** €/L más barata que la media de la provincia, solo si es fiable (≥ 3 muestras) y se nota. */
fun visibleSavings(price: Double, average: Double, samples: Int): Double? {
    if (samples < 3) return null
    val savings = average - price
    return savings.takeIf { it >= MIN_VISIBLE_SAVINGS - 1e-9 }
}
