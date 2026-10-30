package com.example.gasolineras.core.utils

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.PriceUnit
import com.example.gasolineras.core.domain.priceUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Spanish format with decimal comma, without depending on platform APIs. */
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

/** Symbol of the price unit, as printed after a price: "€/L" or "€/kg". A unit symbol is not translated. */
val PriceUnit.symbol: String
    get() = when (this) {
        PriceUnit.PER_LITER -> "€/L"
        PriceUnit.PER_KILOGRAM -> "€/kg"
    }

/** Symbol of the measure of the unit, as printed after a quantity: "L" or "kg". A unit symbol is not translated. */
val PriceUnit.measure: String
    get() = when (this) {
        PriceUnit.PER_LITER -> "L"
        PriceUnit.PER_KILOGRAM -> "kg"
    }

/** "1,659 €/L" for liquid fuels, "1,892 €/kg" for those priced by the kilogram. */
fun formatPrice(price: Double, fuel: FuelType): String = formatDecimal(price, 3) + " " + fuel.priceUnit.symbol

/** "850 m" or "3,4 km" */
fun formatDistance(km: Double): String =
    if (km < 1.0) "${(km * 1000).roundToInt()} m" else formatDecimal(km, 1) + " km"

/** Accepts "1,459" and "1.459". */
fun String.toDecimalText(): Double? = trim().replace(',', '.').toDoubleOrNull()

/** Computes the volume in liters from the total amount paid and the price per liter. */
fun deduceLiters(amount: Double, pricePerLiter: Double): Double {
    if (pricePerLiter <= 0.0 || amount <= 0.0) return 0.0
    return amount / pricePerLiter
}

private val LOWERCASE = setOf("de", "del", "la", "las", "los", "el", "y", "e", "en", "a", "al")
private const val VOWELS = "aeiouáéíóúü"
private val TRAILING_ARTICLE =Regex("""^(.*)\s+\((\w+)\)$""")

/**
 * "AVDA. DE LA CONSTITUCION, 23" -> "Avda. de la Constitucion, 23". The Ministry sends everything in uppercase, which
 * is harder to read. Codes with digits or slashes ("S/N", "N-403", "C/") are respected, and "PALMAS (LAS)" becomes
 * "Las Palmas".
 */
fun String.titleFormat(): String {
    val base = TRAILING_ARTICLE.matchEntire(trim())?.let { "${it.groupValues[2]} ${it.groupValues[1]}" } ?: trim()
    return base.split(' ').filter { it.isNotEmpty() }.mapIndexed { i, word ->
        val minus = word.lowercase()
        when {
            // Codes and abbreviations: with digits ("N-403"), short with a slash ("S/N") or without vowels ("SN").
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

/** The day letters the Ministry uses ("X" is Wednesday), Monday first: they are data, not text. */
private const val MINISTRY_DAY_LETTERS = "LMXJVSD"

/**
 * "L-D: 24H" -> "Abierto 24 h"; "L-V: 06:00-22:00; S: 07:00-14:00" -> one line per range with the days spelled out
 * ("Lun-Vie 06:00-22:00"). Whatever does not fit the format is returned as is.
 */
fun readableSchedule(schedule: String, texts: FormatTexts): String {
    val h = schedule.trim()
    if (h.isEmpty()) return texts.scheduleMissing
    if (h.replace(" ", "").equals("L-D:24H", ignoreCase = true)) return texts.scheduleOpen24h
    return h.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n") { leg ->
        val parts = leg.split(':', limit = 2)
        if (parts.size < 2) return@joinToString leg
        val days = parts[0].trim().split('-').map { letter ->
            val index = MINISTRY_DAY_LETTERS.indexOf(letter.trim().uppercase())
            if (letter.trim().length == 1 && index >= 0) texts.daysShort[index] else letter.trim()
        }
        val hours = parts[1].trim().let { if (it.equals("24H", ignoreCase = true)) texts.hours24 else it }
        "${days.joinToString("–")}  $hours"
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


private fun hour(min: Int): String {
    val m = min % (24 * 60)
    return "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
}

/** "Abierta 24 h", "Abierta · cierra a las 22:00", "Cerrada · abre el lunes a las 6:00". */
fun openingText(state: OpeningStatus, texts: FormatTexts): String = when (state) {
    OpeningStatus.Open24h -> texts.open24h
    is OpeningStatus.Open ->
        if (state.closesAtMinute % (24 * 60) == 0) {
            texts.opensUntilMidnight
        } else {
            "${texts.closesAtPrefix} ${hour(state.closesAtMinute)}"
        }
    is OpeningStatus.Closed -> {
        val moment = state.opensOnDay?.let { "${texts.onDayPrefix} ${texts.daysLong[it.ordinal]} " }.orEmpty()
        "${texts.closedOpensPrefix} $moment${texts.atPrefix} ${hour(state.opensAtMinute)}"
    }
}

/** Version for the card: "24 h", "Cierra 22:00", "Abre lun 6:00". */
fun shortOpeningText(state: OpeningStatus, texts: FormatTexts): String = when (state) {
    OpeningStatus.Open24h -> texts.hours24
    is OpeningStatus.Open -> "${texts.shortClosesPrefix} ${hour(state.closesAtMinute)}"
    is OpeningStatus.Closed -> {
        val day = state.opensOnDay?.let { "${texts.daysShort[it.ordinal].lowercase()} " }.orEmpty()
        "${texts.shortOpensPrefix} $day${hour(state.opensAtMinute)}"
    }
}

/** "83 €" for tank amounts; "9,50 €" for small amounts. */
fun formatEuros(amount: Double): String =
    if (amount >= 10) "${amount.roundToInt()} €" else formatDecimal(amount, 2) + " €"

/** Scope of the summary in the sheet header. */
enum class SummaryScope { NEAR, AREA, SPAIN }

/** "1 gasolinera cerca", "12.034 gasolineras en España". */
fun resultsSummary(n: Int, scope: SummaryScope, texts: FormatTexts): String {
    val where = when (scope) {
        SummaryScope.NEAR -> texts.scopeNear
        SummaryScope.AREA -> texts.scopeArea
        SummaryScope.SPAIN -> texts.scopeCountry
    }
    return when (n) {
        0 -> "${texts.stationsNone} $where"
        1 -> "1 ${texts.stationOne} $where"
        else -> "${withThousands(n)} ${texts.stationsMany} $where"
    }
}

private fun withThousands(n: Int): String = n.toString().reversed().chunked(3).joinToString(".").reversed()
