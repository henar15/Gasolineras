package com.example.gasolineras.core.utils

import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.brandMonogram
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatsTest {

    @Test
    fun `given a 24h schedule when formatting then it reads as open`() {
        assertEquals("Abierto 24 h", readableSchedule("L-D: 24H"))
    }

    @Test
    fun `given a schedule by ranges when formatting then each range takes a line`() {
        assertEquals(
            "Lun\u2013Vie  06:00-22:00\nS\u00e1b  07:00-14:00",
            readableSchedule("L-V: 06:00-22:00; S: 07:00-14:00")
        )
    }

    @Test
    fun `given an empty schedule when formatting then it is blank`() {
        assertEquals("Horario no indicado", readableSchedule(" "))
    }

    @Test
    fun `given a full date when shortening then year and seconds are dropped`() {
        assertEquals("13/10 12:15", shortDate("13/10/2026 12:15:03"))
    }

    @Test
    fun `given a price and a distance when speaking them then the text is natural`() {
        assertEquals("1,659 euros por litro", spokenPrice(1.659))
        assertEquals("850 metros", spokenDistance(0.85))
        assertEquals("3,4 kil\u00f3metros", spokenDistance(3.42))
    }

    @Test
    fun `given a brand name when building the monogram then it extracts representative initials`() {
        assertEquals("PL", brandMonogram("PLENOIL"))
        assertEquals("RP", brandMonogram("REPSOL"))
        assertEquals("CE", brandMonogram("CEPSA"))
        assertEquals("CE", brandMonogram("MOEVE"))
        assertEquals("BA", brandMonogram("BALLENOIL"))
        assertEquals("BP", brandMonogram("BP"))
        assertEquals("SH", brandMonogram("SHELL"))
        assertEquals("GA", brandMonogram("GALP"))
        assertEquals("PX", brandMonogram("PETROPRIX"))
        assertEquals("CA", brandMonogram("CARREFOUR"))
        assertEquals("AS", brandMonogram("A"))
        assertEquals("GS", brandMonogram("   "))
    }

    @Test
    fun `given an amount and a price when deducing liters then the volume is computed`() {
        val liters = deduceLiters(amount = 50.0, pricePerLiter = 1.389)
        assertEquals(36.00, liters, 0.01)
        assertEquals(0.0, deduceLiters(0.0, 1.389), 1e-9)
        assertEquals(0.0, deduceLiters(50.0, 0.0), 1e-9)
        assertEquals(0.0, deduceLiters(-10.0, 1.389), 1e-9)
    }

    @Test
    fun `given a result count when summarizing then number agrees and thousands are used`() {
        assertEquals("Sin gasolineras cerca", resultsSummary(0, SummaryScope.NEAR))
        assertEquals("1 gasolinera cerca", resultsSummary(1, SummaryScope.NEAR))
        assertEquals("23 gasolineras en esta zona", resultsSummary(23, SummaryScope.AREA))
        assertEquals("12.034 gasolineras en España", resultsSummary(12034, SummaryScope.SPAIN))
    }

    @Test
    fun `given an opening status when shortening then it fits on the card`() {
        assertEquals("24 h", shortOpeningText(OpeningStatus.Open24h))
        assertEquals("Cierra 22:00", shortOpeningText(OpeningStatus.Open(closesAtMinute = 22 * 60)))
        assertEquals("Cierra 0:00", shortOpeningText(OpeningStatus.Open(closesAtMinute = 24 * 60)))
        assertEquals("Abre 6:30", shortOpeningText(OpeningStatus.Closed(opensOnDay = null, opensAtMinute = 6 * 60 + 30)))
        assertEquals("Abre lun 6:00", shortOpeningText(OpeningStatus.Closed(opensOnDay = DayOfWeek.MONDAY, opensAtMinute = 6 * 60)))
    }

    @Test
    fun `given more than ten euros when formatting then decimals are dropped`() {
        assertEquals("83 €", formatEuros(82.95))
        assertEquals("9,50 €", formatEuros(9.5))
    }
}
