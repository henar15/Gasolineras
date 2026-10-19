package com.example.gasolineras.core.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime

/** Un tramo de apertura: dias de la semana y minutos desde medianoche [desde, hasta). */
data class Leg(val days: Set<DayOfWeek>, val from: Int, val until: Int)

sealed interface OpeningStatus {
    data object Open24h : OpeningStatus

    /** [cierraMin] = minutos desde medianoche. */
    data class Open(val closesAtMinute: Int) : OpeningStatus

    /** [abreDia] = null si abre hoy mismo. */
    data class Closed(val opensOnDay: DayOfWeek?, val opensAtMinute: Int) : OpeningStatus
}

private val LETTERS = mapOf(
    'L' to DayOfWeek.MONDAY, 'M' to DayOfWeek.TUESDAY, 'X' to DayOfWeek.WEDNESDAY,
    'J' to DayOfWeek.THURSDAY, 'V' to DayOfWeek.FRIDAY, 'S' to DayOfWeek.SATURDAY, 'D' to DayOfWeek.SUNDAY
)

private val LEG = Regex("""^([LMXJVSD])(?:\s*-\s*([LMXJVSD]))?\s*:\s*(.+)$""")
private val HOURS_REGEX = Regex("""^(\d{1,2}):(\d{2})\s*-\s*(\d{1,2}):(\d{2})$""")

/**
 * "L-V: 06:00-22:00; S: 07:00-14:00 y 16:00-20:00; D: 24H" -> tramos. Formato del Ministerio
 * (99,8 % de las 11.513 estaciones a 2026-10-13). null si algo no encaja: mejor no mostrar estado
 * que mostrar uno falso.
 */
fun parseSchedule(schedule: String): List<Leg>? {
    val text = schedule.trim().uppercase()
    if (text.isEmpty()) return null
    val legs = mutableListOf<Leg>()
    for (part in text.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
        val m = LEG.matchEntire(part) ?: return null
        val start = LETTERS.getValue(m.groupValues[1][0])
        val end = m.groupValues[2].firstOrNull()?.let { LETTERS.getValue(it) } ?: start
        val days = daysBetween(start, end)
        val hours = m.groupValues[3].trim()
        if (hours.replace(" ", "") == "24H") {
            legs += Leg(days, 0, MINUTES_PER_DAY)
            continue
        }
        for (band in hours.split(Regex("""\s+Y\s+"""))) {
            val h = HOURS_REGEX.matchEntire(band.trim()) ?: return null
            val (h1, m1, h2, m2) = h.destructured
            val from = h1.toInt() * 60 + m1.toInt()
            // "24:00" o "00:00" como cierre = medianoche.
            val until = (h2.toInt() * 60 + m2.toInt()).let { if (it == 0) MINUTES_PER_DAY else it }
            legs += Leg(days, from, until)
        }
    }
    return legs.takeIf { it.isNotEmpty() }
}

/** Estado a la hora [ahora] (hora local). null si el horario no se entiende. */
fun openingStatus(schedule: String, now: LocalDateTime): OpeningStatus? {
    val legs = parseSchedule(schedule) ?: return null
    if (legs.all { it.from == 0 && it.until == MINUTES_PER_DAY } && legs.flatMap { it.days }.toSet().size == 7) {
        return OpeningStatus.Open24h
    }
    val today = now.dayOfWeek
    val min = now.hour * 60 + now.minute
    val yesterday = DayOfWeek.entries[(today.ordinal + 6) % 7]

    for (t in legs) {
        // Tramo normal de hoy, o tramo nocturno (22:00-06:00) que empezo hoy o ayer.
        val night = t.until <= t.from
        val openToday = today in t.days && (if (night) min >= t.from else min in t.from until t.until)
        val stillFromYesterday = night && yesterday in t.days && min < t.until
        if (openToday) return OpeningStatus.Open(if (night) t.until else t.until % MINUTES_PER_DAY)
        if (stillFromYesterday) return OpeningStatus.Open(t.until)
    }

    // Cerrada: proxima apertura, hoy mas tarde o en los proximos 7 dias.
    for (d in 0..7) {
        val day = DayOfWeek.entries[(today.ordinal + d) % 7]
        val opening = legs.filter { day in it.days && (d > 0 || it.from > min) }.minOfOrNull { it.from }
        if (opening != null) return OpeningStatus.Closed(if (d == 0) null else day, opening)
    }
    return null
}

private const val MINUTES_PER_DAY = 24 * 60

private fun daysBetween(start: DayOfWeek, end: DayOfWeek): Set<DayOfWeek> {
    val days = mutableSetOf<DayOfWeek>()
    var d = start.ordinal
    while (true) {
        days += DayOfWeek.entries[d]
        if (d == end.ordinal) break
        d = (d + 1) % 7
    }
    return days
}
