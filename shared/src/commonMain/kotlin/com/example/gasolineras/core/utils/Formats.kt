package com.example.gasolineras.core.utils

import com.example.gasolineras.core.domain.OpeningStatus
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Formato espanol con coma decimal, sin depender de APIs de plataforma. */
fun formatDecimal(value: Double, decimals: Int): String {
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    val scaled = (abs(value) * factor).roundToLong()
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    val whole = scaled / factor
    if (decimals == 0) return "$sign$whole"
    val fraction = (scaled % factor).toString().padStart(decimals, '0')
    return "$sign$whole,$fraction"
}

/** "1,659 EUR/L" */
fun formatPrice(price: Double): String = formatDecimal(price, 3) + " \u20ac/L"

/** "+0,042 EUR/L" o "-0,042 EUR/L" */
fun formatDifference(difference: Double): String {
    val sign = if (difference > 0) "+" else ""
    return sign + formatDecimal(difference, 3) + " \u20ac/L"
}

/** "850 m" o "3,4 km" */
fun formatDistance(km: Double): String =
    if (km < 1.0) "${(km * 1000).roundToInt()} m" else formatDecimal(km, 1) + " km"

/** Calcula el volumen en litros a partir del importe total pagado y el precio por litro. */
fun deduceLiters(amount: Double, pricePerLiter: Double): Double {
    if (pricePerLiter <= 0.0 || amount <= 0.0) return 0.0
    return amount / pricePerLiter
}

private val LOWERCASE = setOf("de", "del", "la", "las", "los", "el", "y", "e", "en", "a", "al")
private const val VOWELS = "aeiou\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc"
private val TRAILING_ARTICLE =Regex("""^(.*)\s+\((\w+)\)$""")

/**
 * "AVDA. DE LA CONSTITUCION, 23" -> "Avda. de la Constitucion, 23". El Ministerio lo manda todo en
 * mayusculas, que se lee peor. Codigos con cifras o barras ("S/N", "N-403", "C/") se respetan, y
 * "PALMAS (LAS)" pasa a "Las Palmas".
 */
fun String.titleFormat(): String {
    val base = TRAILING_ARTICLE.matchEntire(trim())?.let { "${it.groupValues[2]} ${it.groupValues[1]}" } ?: trim()
    return base.split(' ').filter { it.isNotEmpty() }.mapIndexed { i, word ->
        val minus = word.lowercase()
        when {
            // Codigos y abreviaturas: con cifras ("N-403"), cortos con barra ("S/N") o sin vocales ("SN").
            word.any { it.isDigit() } || word.contains('/') && word.length <= 3 -> word
            minus.trimEnd('.') == "km" -> "Km" + word.drop(2)
            word.length <= 3 && minus.none { it in VOWELS } -> word
            i > 0 && minus in LOWERCASE -> minus
            // "C/DOCTOR" -> "C/Doctor", "SAN-JUAN" -> "San-Juan".
            else -> minus.split('/').joinToString("/") { part ->
                part.split('-').joinToString("-") { chunk -> chunk.replaceFirstChar { it.uppercase() } }
            }
        }
    }.joinToString(" ")
}

private val DAYS = mapOf(
    "L" to "Lun", "M" to "Mar", "X" to "Mi\u00e9", "J" to "Jue", "V" to "Vie", "S" to "S\u00e1b", "D" to "Dom"
)

/**
 * "L-D: 24H" -> "Abierto 24 h"; "L-V: 06:00-22:00; S: 07:00-14:00" -> una linea por tramo con los dias
 * escritos ("Lun-Vie 06:00-22:00"). Lo que no encaje con el formato se devuelve tal cual.
 */
fun readableSchedule(schedule: String): String {
    val h = schedule.trim()
    if (h.isEmpty()) return "Horario no indicado"
    if (h.replace(" ", "").equals("L-D:24H", ignoreCase = true)) return "Abierto 24 h"
    return h.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n") { leg ->
        val parts = leg.split(':', limit = 2)
        if (parts.size < 2) return@joinToString leg
        val days = parts[0].trim().split('-').map { DAYS[it.trim().uppercase()] ?: it.trim() }
        val hours = parts[1].trim().let { if (it.equals("24H", ignoreCase = true)) "24 h" else it }
        "${days.joinToString("\u2013")}  $hours"
    }
}

/** "13/10/2026 12:15:03" -> "13/10 12:15". */
fun shortDate(date: String): String {
    val parts = date.trim().split(' ')
    if (parts.size < 2) return date
    val day = parts[0].split('/').take(2).joinToString("/")
    val hour = parts[1].split(':').take(2).joinToString(":")
    return "$day $hour"
}

/** Para lectores de pantalla: "1,659 euros por litro" en vez de leer el simbolo. */
fun spokenPrice(price: Double): String = formatDecimal(price, 3) + " euros por litro"

/** "850 metros" / "3,4 kil\u00f3metros". */
fun spokenDistance(km: Double): String =
    if (km < 1.0) "${(km * 1000).roundToInt()} metros" else formatDecimal(km, 1) + " kil\u00f3metros"

private val DAY_NAME = listOf("lunes", "martes", "mi\u00e9rcoles", "jueves", "viernes", "s\u00e1bado", "domingo")

private fun hour(min: Int): String {
    val m = min % (24 * 60)
    return "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
}

/** "Abierta 24 h", "Abierta \u00b7 cierra a las 22:00", "Cerrada \u00b7 abre el lunes a las 6:00". */
fun openingText(state: OpeningStatus): String = when (state) {
    OpeningStatus.Open24h -> "Abierta 24 h"
    is OpeningStatus.Open ->
        if (state.closesAtMinute % (24 * 60) == 0) "Abierta \u00b7 cierra a medianoche"
        else "Abierta \u00b7 cierra a las ${hour(state.closesAtMinute)}"
    is OpeningStatus.Closed -> {
        val moment = state.opensOnDay?.let { "el ${DAY_NAME[it.ordinal]} " }.orEmpty()
        "Cerrada \u00b7 abre ${moment}a las ${hour(state.opensAtMinute)}"
    }
}

private val SHORT_DAY = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")

/** Versión para la tarjeta: "24 h", "Cierra 22:00", "Abre lun 6:00". */
fun shortOpeningText(state: OpeningStatus): String = when (state) {
    OpeningStatus.Open24h -> "24 h"
    is OpeningStatus.Open -> "Cierra ${hour(state.closesAtMinute)}"
    is OpeningStatus.Closed -> {
        val day = state.opensOnDay?.let { "${SHORT_DAY[it.ordinal]} " }.orEmpty()
        "Abre $day${hour(state.opensAtMinute)}"
    }
}

/** "83 €" para importes de depósito; "9,50 €" para importes pequeños. */
fun formatEuros(amount: Double): String =
    if (amount >= 10) "${amount.roundToInt()} €" else formatDecimal(amount, 2) + " €"

/** Ambito del resumen de la cabecera del sheet. */
enum class SummaryScope(val text: String) {
    NEAR("cerca"),
    AREA("en esta zona"),
    SPAIN("en España")
}

/** "1 gasolinera cerca", "12.034 gasolineras en España". */
fun resultsSummary(n: Int, scope: SummaryScope): String = when (n) {
    0 -> "Sin gasolineras ${scope.text}"
    1 -> "1 gasolinera ${scope.text}"
    else -> "${withThousands(n)} gasolineras ${scope.text}"
}

private fun withThousands(n: Int): String = n.toString().reversed().chunked(3).joinToString(".").reversed()
