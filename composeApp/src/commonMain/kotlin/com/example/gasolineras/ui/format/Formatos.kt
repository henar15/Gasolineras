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

private val MINUSCULAS = setOf("de", "del", "la", "las", "los", "el", "y", "e", "en", "a", "al")
private val ARTICULO_FINAL = Regex("""^(.*)\s+\((\w+)\)$""")

/**
 * "AVDA. DE LA CONSTITUCION, 23" -> "Avda. de la Constitucion, 23". El Ministerio lo manda todo en
 * mayusculas, que se lee peor. Codigos con cifras o barras ("S/N", "N-403", "C/") se respetan, y
 * "PALMAS (LAS)" pasa a "Las Palmas".
 */
fun String.formatoTitulo(): String {
    val base = ARTICULO_FINAL.matchEntire(trim())?.let { "${it.groupValues[2]} ${it.groupValues[1]}" } ?: trim()
    return base.split(' ').filter { it.isNotEmpty() }.mapIndexed { i, palabra ->
        val minus = palabra.lowercase()
        when {
            palabra.any { it.isDigit() } || palabra.contains('/') && palabra.length <= 3 -> palabra
            i > 0 && minus in MINUSCULAS -> minus
            else -> minus.split('-').joinToString("-") { trozo ->
                trozo.replaceFirstChar { it.uppercase() }
            }
        }
    }.joinToString(" ")
}
