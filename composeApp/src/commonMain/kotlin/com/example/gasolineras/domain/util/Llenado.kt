package com.example.gasolineras.domain.util

/** Lo que cuesta llenar un depósito de [litros] vacío; null si no hay depósito configurado. */
fun costeDeposito(precio: Double, litros: Int): Double? = if (litros <= 0) null else precio * litros

/** Umbral para que el ahorro frente a la media se note (por debajo es ruido de redondeo). */
const val AHORRO_MINIMO_VISIBLE = 0.03

/** €/L más barata que la media de la provincia, solo si es fiable (≥ 3 muestras) y se nota. */
fun ahorroVisible(precio: Double, media: Double, muestras: Int): Double? {
    if (muestras < 3) return null
    val ahorro = media - precio
    return ahorro.takeIf { it >= AHORRO_MINIMO_VISIBLE - 1e-9 }
}
