package com.example.gasolineras.domain.util

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScheduleTest {

    // 2026-10-13 es martes.
    private fun tuesday(h: Int, m: Int = 0) = LocalDateTime(2026, 10, 13, h, m)
    private fun saturday(h: Int, m: Int = 0) = LocalDateTime(2026, 10, 17, h, m)

    @Test
    fun `given a 24 hours schedule when checking then it is always open`() {
        assertEquals(OpeningStatus.Open24h, openingStatus("L-D: 24H", tuesday(3)))
    }

    @Test
    fun `given a simple schedule when checking then it is open and closed at the right times`() {
        assertEquals(OpeningStatus.Open(22 * 60), openingStatus("L-D: 06:00-22:00", tuesday(12)))
        assertEquals(OpeningStatus.Closed(null, 6 * 60), openingStatus("L-D: 06:00-22:00", tuesday(5)))
        // Pasadas las 22:00 abre al dia siguiente.
        assertEquals(
            OpeningStatus.Closed(DayOfWeek.WEDNESDAY, 6 * 60),
            openingStatus("L-D: 06:00-22:00", tuesday(23))
        )
    }

    @Test
    fun `given split ranges and weekends when parsing then the legs are correct`() {
        val h = "L-V: 7:00-14:00 y 16:00-20:00; S: 09:00-14:00"
        assertEquals(OpeningStatus.Closed(null, 16 * 60), openingStatus(h, tuesday(15)))
        assertEquals(OpeningStatus.Open(14 * 60), openingStatus(h, saturday(10)))
        // Sabado por la tarde: el domingo cierra, abre el lunes.
        assertEquals(OpeningStatus.Closed(DayOfWeek.MONDAY, 7 * 60), openingStatus(h, saturday(18)))
    }

    @Test
    fun `given tolerated formats when parsing then they are understood`() {
        assertEquals(OpeningStatus.Open(21 * 60), openingStatus("L-S: 8:00 -21:00", tuesday(9)))
    }

    @Test
    fun `given an unknown schedule when checking then there is no status`() {
        assertNull(openingStatus("CONSULTAR", tuesday(9)))
        assertNull(openingStatus("", tuesday(9)))
    }
}
