package com.example.gasolineras.ui.format

import com.example.gasolineras.domain.util.EstadoApertura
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

/** Calcula el volumen en litros a partir del importe total pagado y el precio por litro. */
fun deducirLitros(importe: Double, precioLitro: Double): Double {
    if (precioLitro <= 0.0 || importe <= 0.0) return 0.0
    return importe / precioLitro
}

private val MINUSCULAS = setOf("de", "del", "la", "las", "los", "el", "y", "e", "en", "a", "al")
private const val VOCALES = "aeiou\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc"
private val ARTICULO_FINAL =Regex("""^(.*)\s+\((\w+)\)$""")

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
            // Codigos y abreviaturas: con cifras ("N-403"), cortos con barra ("S/N") o sin vocales ("SN").
            palabra.any { it.isDigit() } || palabra.contains('/') && palabra.length <= 3 -> palabra
            minus.trimEnd('.') == "km" -> "Km" + palabra.drop(2)
            palabra.length <= 3 && minus.none { it in VOCALES } -> palabra
            i > 0 && minus in MINUSCULAS -> minus
            // "C/DOCTOR" -> "C/Doctor", "SAN-JUAN" -> "San-Juan".
            else -> minus.split('/').joinToString("/") { parte ->
                parte.split('-').joinToString("-") { trozo -> trozo.replaceFirstChar { it.uppercase() } }
            }
        }
    }.joinToString(" ")
}

private val DIAS = mapOf(
    "L" to "Lun", "M" to "Mar", "X" to "Mi\u00e9", "J" to "Jue", "V" to "Vie", "S" to "S\u00e1b", "D" to "Dom"
)

/**
 * "L-D: 24H" -> "Abierto 24 h"; "L-V: 06:00-22:00; S: 07:00-14:00" -> una linea por tramo con los dias
 * escritos ("Lun-Vie 06:00-22:00"). Lo que no encaje con el formato se devuelve tal cual.
 */
fun horarioLegible(horario: String): String {
    val h = horario.trim()
    if (h.isEmpty()) return "Horario no indicado"
    if (h.replace(" ", "").equals("L-D:24H", ignoreCase = true)) return "Abierto 24 h"
    return h.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n") { tramo ->
        val partes = tramo.split(':', limit = 2)
        if (partes.size < 2) return@joinToString tramo
        val dias = partes[0].trim().split('-').map { DIAS[it.trim().uppercase()] ?: it.trim() }
        val horas = partes[1].trim().let { if (it.equals("24H", ignoreCase = true)) "24 h" else it }
        "${dias.joinToString("\u2013")}  $horas"
    }
}

/** "13/10/2026 12:15:03" -> "13/10 12:15". */
fun fechaCorta(fecha: String): String {
    val partes = fecha.trim().split(' ')
    if (partes.size < 2) return fecha
    val dia = partes[0].split('/').take(2).joinToString("/")
    val hora = partes[1].split(':').take(2).joinToString(":")
    return "$dia $hora"
}

/** Para lectores de pantalla: "1,659 euros por litro" en vez de leer el simbolo. */
fun precioHablado(precio: Double): String = formatearDecimal(precio, 3) + " euros por litro"

/** "850 metros" / "3,4 kil\u00f3metros". */
fun distanciaHablada(km: Double): String =
    if (km < 1.0) "${(km * 1000).roundToInt()} metros" else formatearDecimal(km, 1) + " kil\u00f3metros"

private val NOMBRE_DIA = listOf("lunes", "martes", "mi\u00e9rcoles", "jueves", "viernes", "s\u00e1bado", "domingo")

private fun hora(min: Int): String {
    val m = min % (24 * 60)
    return "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
}

/** "Abierta 24 h", "Abierta \u00b7 cierra a las 22:00", "Cerrada \u00b7 abre el lunes a las 6:00". */
fun textoApertura(estado: EstadoApertura): String = when (estado) {
    EstadoApertura.Abierta24h -> "Abierta 24 h"
    is EstadoApertura.Abierta ->
        if (estado.cierraMin % (24 * 60) == 0) "Abierta \u00b7 cierra a medianoche"
        else "Abierta \u00b7 cierra a las ${hora(estado.cierraMin)}"
    is EstadoApertura.Cerrada -> {
        val cuando = estado.abreDia?.let { "el ${NOMBRE_DIA[it.ordinal]} " }.orEmpty()
        "Cerrada \u00b7 abre ${cuando}a las ${hora(estado.abreMin)}"
    }
}

private val DIA_CORTO = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")

/** Versión para la tarjeta: "24 h", "Cierra 22:00", "Abre lun 6:00". */
fun textoAperturaCorto(estado: EstadoApertura): String = when (estado) {
    EstadoApertura.Abierta24h -> "24 h"
    is EstadoApertura.Abierta -> "Cierra ${hora(estado.cierraMin)}"
    is EstadoApertura.Cerrada -> {
        val dia = estado.abreDia?.let { "${DIA_CORTO[it.ordinal]} " }.orEmpty()
        "Abre $dia${hora(estado.abreMin)}"
    }
}

/** "83 €" para importes de depósito; "9,50 €" para importes pequeños. */
fun formatearEuros(importe: Double): String =
    if (importe >= 10) "${importe.roundToInt()} €" else formatearDecimal(importe, 2) + " €"

/** Ambito del resumen de la cabecera del sheet. */
enum class AmbitoResumen(val texto: String) {
    CERCA("cerca"),
    ZONA("en esta zona"),
    ESPANA("en España")
}

/** "1 gasolinera cerca", "12.034 gasolineras en España". */
fun resumenResultados(n: Int, ambito: AmbitoResumen): String = when (n) {
    0 -> "Sin gasolineras ${ambito.texto}"
    1 -> "1 gasolinera ${ambito.texto}"
    else -> "${conMiles(n)} gasolineras ${ambito.texto}"
}

private fun conMiles(n: Int): String = n.toString().reversed().chunked(3).joinToString(".").reversed()
