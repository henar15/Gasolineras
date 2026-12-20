package com.example.gasolineras.core.ui.components

import com.example.gasolineras.core.domain.OpeningStatus
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OpeningStatusColorTest {

    @Test
    fun `given a station closing within an hour when checking then it is closing soon`() {
        // GIVEN
        val now = LocalDateTime(2026, 10, 19, 21, 30)
        val closesAt22 = OpeningStatus.Open(closesAtMinute = 22 * 60)

        // WHEN / THEN
        assertTrue(isClosingSoon(closesAt22, now))
    }

    @Test
    fun `given a station closing past midnight within an hour when checking then it wraps around`() {
        // GIVEN
        val now = LocalDateTime(2026, 10, 19, 23, 30)
        val closesAt0015 = OpeningStatus.Open(closesAtMinute = 15)

        // WHEN / THEN
        assertTrue(isClosingSoon(closesAt0015, now))
    }

    @Test
    fun `given a station closing in more than an hour when checking then it is not closing soon`() {
        // GIVEN
        val now = LocalDateTime(2026, 10, 19, 20, 0)
        val closesAt22 = OpeningStatus.Open(closesAtMinute = 22 * 60)

        // WHEN / THEN
        assertFalse(isClosingSoon(closesAt22, now))
    }

    @Test
    fun `given a station on its exact closing minute when checking then it is still closing soon`() {
        // GIVEN
        val now = LocalDateTime(2026, 10, 19, 22, 0)
        val closesAt22 = OpeningStatus.Open(closesAtMinute = 22 * 60)

        // WHEN / THEN
        assertTrue(isClosingSoon(closesAt22, now))
    }
}
