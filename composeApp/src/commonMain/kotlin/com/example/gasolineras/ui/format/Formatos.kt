package com.example.gasolineras.ui.format

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Formato espanol con coma decimal, sin depender de APIs de plataforma. */
fun formatearDecimal(valor: Double, decimales: Int): String {
    var factor = 1L
    repeat(decimales) { factor *= 10 }
    val escalado = (abs(valor) * factor).roundToLong()
    val signo = if (valor < 0 && escalado != 0L) "-" else ""
    val entero = escalado / factor
    if (decimales == 0) return "$signo$entero"
    val fraccion = (escalado % factor).toString().padStart(decimales, '0')
    return "$signo$entero,$fraccion"
}

/** "1,659 EUR/L" */
fun formatearPrecio(precio: Double): String = formatearDecimal(precio, 3) + " \u20ac/L"

/** "+0,042 EUR/L" o "-0,042 EUR/L" */
fun formatearDiferencia(diferencia: Double): String {
    val signo = if (diferencia > 0) "+" else ""
    return signo + formatearDecimal(diferencia, 3) + " \u20ac/L"
}

/** "850 m" o "3,4 km" */
fun formatearDistancia(km: Double): String =
    if (km < 1.0) "${(km * 1000).roundToInt()} m" else formatearDecimal(km, 1) + " km"
