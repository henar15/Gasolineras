package com.example.gasolineras.domain.util

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime

/** Un tramo de apertura: dias de la semana y minutos desde medianoche [desde, hasta). */
data class Tramo(val dias: Set<DayOfWeek>, val desde: Int, val hasta: Int)

sealed interface EstadoApertura {
    data object Abierta24h : EstadoApertura

    /** [cierraMin] = minutos desde medianoche. */
    data class Abierta(val cierraMin: Int) : EstadoApertura

    /** [abreDia] = null si abre hoy mismo. */
    data class Cerrada(val abreDia: DayOfWeek?, val abreMin: Int) : EstadoApertura
}

private val LETRAS = mapOf(
    'L' to DayOfWeek.MONDAY, 'M' to DayOfWeek.TUESDAY, 'X' to DayOfWeek.WEDNESDAY,
    'J' to DayOfWeek.THURSDAY, 'V' to DayOfWeek.FRIDAY, 'S' to DayOfWeek.SATURDAY, 'D' to DayOfWeek.SUNDAY
)

private val TRAMO = Regex("""^([LMXJVSD])(?:\s*-\s*([LMXJVSD]))?\s*:\s*(.+)$""")
private val HORAS = Regex("""^(\d{1,2}):(\d{2})\s*-\s*(\d{1,2}):(\d{2})$""")

/**
 * "L-V: 06:00-22:00; S: 07:00-14:00 y 16:00-20:00; D: 24H" -> tramos. Formato del Ministerio
 * (99,8 % de las 11.513 estaciones a 2026-10-13). null si algo no encaja: mejor no mostrar estado
 * que mostrar uno falso.
 */
fun parsearHorario(horario: String): List<Tramo>? {
    val texto = horario.trim().uppercase()
    if (texto.isEmpty()) return null
    val tramos = mutableListOf<Tramo>()
    for (parte in texto.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
        val m = TRAMO.matchEntire(parte) ?: return null
        val inicio = LETRAS.getValue(m.groupValues[1][0])
        val fin = m.groupValues[2].firstOrNull()?.let { LETRAS.getValue(it) } ?: inicio
        val dias = diasEntre(inicio, fin)
        val horas = m.groupValues[3].trim()
        if (horas.replace(" ", "") == "24H") {
            tramos += Tramo(dias, 0, MINUTOS_DIA)
            continue
        }
        for (franja in horas.split(Regex("""\s+Y\s+"""))) {
            val h = HORAS.matchEntire(franja.trim()) ?: return null
            val (h1, m1, h2, m2) = h.destructured
            val desde = h1.toInt() * 60 + m1.toInt()
            // "24:00" o "00:00" como cierre = medianoche.
            val hasta = (h2.toInt() * 60 + m2.toInt()).let { if (it == 0) MINUTOS_DIA else it }
            tramos += Tramo(dias, desde, hasta)
        }
    }
    return tramos.takeIf { it.isNotEmpty() }
}

/** Estado a la hora [ahora] (hora local). null si el horario no se entiende. */
fun estadoApertura(horario: String, ahora: LocalDateTime): EstadoApertura? {
    val tramos = parsearHorario(horario) ?: return null
    if (tramos.all { it.desde == 0 && it.hasta == MINUTOS_DIA } && tramos.flatMap { it.dias }.toSet().size == 7) {
        return EstadoApertura.Abierta24h
    }
    val hoy = ahora.dayOfWeek
    val min = ahora.hour * 60 + ahora.minute
    val ayer = DayOfWeek.entries[(hoy.ordinal + 6) % 7]

    for (t in tramos) {
        // Tramo normal de hoy, o tramo nocturno (22:00-06:00) que empezo hoy o ayer.
        val nocturno = t.hasta <= t.desde
        val abiertaHoy = hoy in t.dias && (if (nocturno) min >= t.desde else min in t.desde until t.hasta)
        val siguePorAyer = nocturno && ayer in t.dias && min < t.hasta
        if (abiertaHoy) return EstadoApertura.Abierta(if (nocturno) t.hasta else t.hasta % MINUTOS_DIA)
        if (siguePorAyer) return EstadoApertura.Abierta(t.hasta)
    }

    // Cerrada: proxima apertura, hoy mas tarde o en los proximos 7 dias.
    for (d in 0..7) {
        val dia = DayOfWeek.entries[(hoy.ordinal + d) % 7]
        val apertura = tramos.filter { dia in it.dias && (d > 0 || it.desde > min) }.minOfOrNull { it.desde }
        if (apertura != null) return EstadoApertura.Cerrada(if (d == 0) null else dia, apertura)
    }
    return null
}

private const val MINUTOS_DIA = 24 * 60

private fun diasEntre(inicio: DayOfWeek, fin: DayOfWeek): Set<DayOfWeek> {
    val dias = mutableSetOf<DayOfWeek>()
    var d = inicio.ordinal
    while (true) {
        dias += DayOfWeek.entries[d]
        if (d == fin.ordinal) break
        d = (d + 1) % 7
    }
    return dias
}
