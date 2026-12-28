package com.example.gasolineras.core.utils

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.PriceUnit
import com.example.gasolineras.core.domain.brandMonogram
import com.example.gasolineras.testing.spanishFormatTexts
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatsTest {

    private val texts = spanishFormatTexts()

    @Test
    fun `given a 24h schedule when formatting then it reads as open`() {
        assertEquals("Abierto 24 h", readableSchedule("L-D: 24H", texts))
    }

    @Test
    fun `given english texts when formatting a 24h schedule then it matches scheduleOpen24h`() {
        val english = texts.copy(scheduleOpen24h = "Open 24 h")
        assertEquals(english.scheduleOpen24h, readableSchedule("L-D: 24H", english))
        assertEquals(
            "Lun–Vie  24 h\nSáb  08:00-14:00",
            readableSchedule("L-V: 24H; S: 08:00-14:00", english)
        )
    }

    @Test
    fun `given a schedule by ranges when formatting then each range takes a line`() {
        assertEquals(
            "Lun–Vie  06:00-22:00\nSáb  07:00-14:00",
            readableSchedule("L-V: 06:00-22:00; S: 07:00-14:00", texts)
        )
    }

    @Test
    fun `given an empty schedule when formatting then it is blank`() {
        assertEquals("Horario no indicado", readableSchedule(" ", texts))
    }

    @Test
    fun `given a full date when shortening then year and seconds are dropped`() {
        assertEquals("13/10 12:15", shortDate("13/10/2026 12:15:03"))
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
        assertEquals("Sin gasolineras cerca", resultsSummary(0, SummaryScope.NEAR, texts))
        assertEquals("1 gasolinera cerca", resultsSummary(1, SummaryScope.NEAR, texts))
        assertEquals("23 gasolineras en esta zona", resultsSummary(23, SummaryScope.AREA, texts))
        assertEquals("12.034 gasolineras en España", resultsSummary(12034, SummaryScope.SPAIN, texts))
    }

    @Test
    fun `given an opening status when shortening then it fits on the card`() {
        assertEquals("24 h", shortOpeningText(OpeningStatus.Open24h, texts))
        assertEquals("Cierra 22:00", shortOpeningText(OpeningStatus.Open(closesAtMinute = 22 * 60), texts))
        assertEquals("Cierra 0:00", shortOpeningText(OpeningStatus.Open(closesAtMinute = 24 * 60), texts))
        assertEquals(
            "Abre 6:30",
            shortOpeningText(OpeningStatus.Closed(opensOnDay = null, opensAtMinute = 6 * 60 + 30), texts)
        )
        assertEquals(
            "Abre lun 6:00",
            shortOpeningText(OpeningStatus.Closed(opensOnDay = DayOfWeek.MONDAY, opensAtMinute = 6 * 60), texts)
        )
    }

    @Test
    fun `given an opening status when describing it then the sentence follows the state`() {
        // GIVEN / WHEN / THEN
        assertEquals("Abierta 24 h", openingText(OpeningStatus.Open24h, texts))
        assertEquals("Abierta · cierra a las 22:00", openingText(OpeningStatus.Open(closesAtMinute = 22 * 60), texts))
        assertEquals("Abierta · cierra a medianoche", openingText(OpeningStatus.Open(closesAtMinute = 24 * 60), texts))
        assertEquals(
            "Cerrada · abre a las 6:30",
            openingText(OpeningStatus.Closed(opensOnDay = null, opensAtMinute = 6 * 60 + 30), texts)
        )
        assertEquals(
            "Cerrada · abre el lunes a las 6:00",
            openingText(OpeningStatus.Closed(opensOnDay = DayOfWeek.MONDAY, opensAtMinute = 6 * 60), texts)
        )
    }

    @Test
    fun `given more than ten euros when formatting then decimals are dropped`() {
        assertEquals("83 €", formatEuros(82.95))
        assertEquals("9,50 €", formatEuros(9.5))
    }

    @Test
    fun `given natural gas fuels when formatting a price then the unit is euros per kilogram`() {
        // GIVEN
        val price = 1.892

        // WHEN
        val cng = formatPrice(price, FuelType.CNG)
        val lng = formatPrice(price, FuelType.LNG)
        val biogas = formatPrice(price, FuelType.BIOGAS_CNG)

        // THEN
        assertEquals("1,892 €/kg", cng)
        assertEquals("1,892 €/kg", lng)
        assertEquals("1,892 €/kg", biogas)
    }

    @Test
    fun `given hydrogen when formatting a price then the unit is euros per kilogram`() {
        // GIVEN
        val price = 9.9

        // WHEN
        val formatted = formatPrice(price, FuelType.HYDROGEN)

        // THEN
        assertEquals("9,900 €/kg", formatted)
    }

    @Test
    fun `given liquid fuels when formatting a price then the unit is euros per liter`() {
        // GIVEN / WHEN
        val lpg = formatPrice(1.1, FuelType.LPG)
        val gasoline = formatPrice(1.659, FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals("1,100 €/L", lpg)
        assertEquals("1,659 €/L", gasoline)
    }

    @Test
    fun `given a price unit when reading its symbol and measure then they match the unit`() {
        // GIVEN / WHEN / THEN
        assertEquals("€/L", PriceUnit.PER_LITER.symbol)
        assertEquals("L", PriceUnit.PER_LITER.measure)
        assertEquals("€/kg", PriceUnit.PER_KILOGRAM.symbol)
        assertEquals("kg", PriceUnit.PER_KILOGRAM.measure)
    }
}
