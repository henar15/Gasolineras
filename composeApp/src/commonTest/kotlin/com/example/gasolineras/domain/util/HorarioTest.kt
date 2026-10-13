package com.example.gasolineras.domain.util

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HorarioTest {

    // 2026-10-13 es martes.
    private fun martes(h: Int, m: Int = 0) = LocalDateTime(2026, 10, 13, h, m)
    private fun sabado(h: Int, m: Int = 0) = LocalDateTime(2026, 10, 17, h, m)

    @Test
    fun veinticuatroHoras() {
        assertEquals(EstadoApertura.Abierta24h, estadoApertura("L-D: 24H", martes(3)))
    }

    @Test
    fun abiertaYCerradaEnHorarioSimple() {
        assertEquals(EstadoApertura.Abierta(22 * 60), estadoApertura("L-D: 06:00-22:00", martes(12)))
        assertEquals(EstadoApertura.Cerrada(null, 6 * 60), estadoApertura("L-D: 06:00-22:00", martes(5)))
        // Pasadas las 22:00 abre al dia siguiente.
        assertEquals(
            EstadoApertura.Cerrada(DayOfWeek.WEDNESDAY, 6 * 60),
            estadoApertura("L-D: 06:00-22:00", martes(23))
        )
    }

    @Test
    fun tramosPartidosYFinDeSemana() {
        val h = "L-V: 7:00-14:00 y 16:00-20:00; S: 09:00-14:00"
        assertEquals(EstadoApertura.Cerrada(null, 16 * 60), estadoApertura(h, martes(15)))
        assertEquals(EstadoApertura.Abierta(14 * 60), estadoApertura(h, sabado(10)))
        // Sabado por la tarde: el domingo cierra, abre el lunes.
        assertEquals(EstadoApertura.Cerrada(DayOfWeek.MONDAY, 7 * 60), estadoApertura(h, sabado(18)))
    }

    @Test
    fun formatosTolerados() {
        assertEquals(EstadoApertura.Abierta(21 * 60), estadoApertura("L-S: 8:00 -21:00", martes(9)))
    }

    @Test
    fun horarioDesconocidoNoDaEstado() {
        assertNull(estadoApertura("CONSULTAR", martes(9)))
        assertNull(estadoApertura("", martes(9)))
    }
}
