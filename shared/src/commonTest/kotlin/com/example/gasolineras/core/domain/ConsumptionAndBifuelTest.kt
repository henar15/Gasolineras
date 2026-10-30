package com.example.gasolineras.core.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConsumptionAndBifuelTest {

    private fun r(km: Int?, liters: Double, full: Boolean = true, c: FuelType = FuelType.LPG, price: Double = 1.0) =
        Refuel(id = km?.toString() ?: "0", dateMs = 0, fuel = c, liters = liters, pricePerLiter = price,
            odometerKm = km, full = full)
    @Test
    fun `given tank and consumption when estimating range then it computes the theoretical km`() {
        val v = Vehicle(tankLiters = 50, consumptionL100 = 6.5)
        val km = estimatedRangeKm(v.tankLiters, v.consumptionL100)
        assertEquals(769, km)
        assertEquals(0, estimatedRangeKm(0, 6.5))
        assertEquals(0, estimatedRangeKm(50, 0.0))
        assertEquals(0, estimatedRangeKm(-10, 6.5))
    }

    @Test
    fun `given full-to-full refuels when computing consumption then it uses the fuel between fill-ups`() {
        val items = listOf(
            r(1000, 30.0),
            r(1300, 10.0, full = false),
            r(1500, 25.0), // 35 L in 500 km
            r(1900, 30.0, c = FuelType.GASOLINE_95_E5) // another fuel: does not count
        )
        val c = realConsumption(items, FuelType.LPG)!!
        assertEquals(7.0, c.l100, 1e-9)
        assertEquals(500, c.km)
    }

    @Test
    fun `given fewer than two full fill-ups when computing consumption then there is none`() {
        assertNull(realConsumption(listOf(r(1000, 30.0), r(1200, 10.0, full = false)), FuelType.LPG))
        assertNull(realConsumption(listOf(r(null, 30.0), r(null, 30.0)), FuelType.LPG))
    }

    @Test
    fun `given a list of refuels when computing cost per 100 km then the first one is ignored`() {
        val items = listOf(r(1000, 40.0, price = 1.0), r(1500, 35.0, price = 1.0), r(2000, 30.0, price = 1.5))
        // (35 + 45) euros in 1000 km
        assertEquals(8.0, costPer100Km(items)!!, 1e-9)
    }

    @Test
    fun `given refuels in several months when grouping then spend is grouped and sorted by month`() {
        val area = TimeZone.UTC
        fun position(date: LocalDate, amount: Double) =
            Refuel("0", date.atStartOfDayIn(area).toEpochMilliseconds(), FuelType.LPG, amount, 1.0)
        val months = spendByMonth(
            listOf(position(LocalDate(2026, 9, 3), 20.0), position(LocalDate(2026, 10, 1), 30.0), position(LocalDate(2026, 9, 20), 25.0)),
            area
        )
        assertEquals(listOf(10, 9), months.map { it.month })
        assertEquals(45.0, months[1].amount, 1e-9)
    }

    @Test
    fun `given cheaper Mondays when finding the best day then it detects Monday`() {
        val monday = LocalDate(2026, 9, 7)
        val prices = (0 until 21).map { i ->
            val date = monday.plus(DatePeriod(days = i))
            date to if (date.dayOfWeek == DayOfWeek.MONDAY) 1.40 else 1.47
        }
        val differences = differenceByWeekday(prices)
        assertEquals(DayOfWeek.MONDAY, differences.minByOrNull { it.value }!!.key)
        assertTrue(differences.getValue(DayOfWeek.MONDAY) < -0.05)
    }

    @Test
    fun `given too little history when finding the best day then there is no result`() {
        assertTrue(differenceByWeekday(listOf(LocalDate(2026, 9, 7) to 1.4)).isEmpty())
    }

    @Test
    fun `given a gasoline bifuel when computing the total range then the two tanks add up`() {
        // GIVEN: Dacia Hybrid-G 150 data: 50 L of gasoline at 5,5 and 50 L of LPG (40 L usable) at 7,1; Dacia declares
        // 1.500 km WLTP for the Duster
        val v = Vehicle(tankLiters = 50, consumptionL100 = 5.5, bifuelLpg = true, lpgTankLiters = 50, lpgConsumptionL100 = 7.1)

        // THEN: 909 km on gasoline + 563 km on LPG
        assertEquals(563.38, v.lpgRangeKm, 0.01)
        assertEquals(1472.47, v.totalRangeKm, 0.01)
    }

    @Test
    fun `given the base fuels of an LPG car when listing them then only gasolines are offered`() {
        // THEN
        assertTrue(Vehicle.BASE_LPG_FUELS.isNotEmpty())
        assertTrue(Vehicle.BASE_LPG_FUELS.none { it.isDiesel })
    }

    @Test
    fun `given a bifuel when asking the LPG consumption then it is the one the user set`() {
        // GIVEN
        val v = Vehicle(bifuelLpg = true, consumptionL100 = 6.0, lpgConsumptionL100 = 8.5)

        // THEN
        assertEquals(8.5, v.lpgL100)
    }

    @Test
    fun `given a diesel car when switching the bifuel on then it moves to gasoline`() {
        // GIVEN
        val diesel = Vehicle(baseFuel = FuelType.DIESEL_A)

        // WHEN
        val withLpg = diesel.withBifuel(true)

        // THEN
        assertEquals(diesel.copy(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5), withLpg)
    }

    @Test
    fun `given a gasoline car when switching the bifuel on then it keeps its gasoline`() {
        // GIVEN
        val gasoline = Vehicle(baseFuel = FuelType.GASOLINE_98_E5)

        // WHEN
        val withLpg = gasoline.withBifuel(true)

        // THEN
        assertEquals(gasoline.copy(bifuelLpg = true), withLpg)
    }

    @Test
    fun `given a bifuel when switching it off then the base fuel does not change`() {
        // GIVEN
        val bifuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E10)

        // WHEN
        val without = bifuel.withBifuel(false)

        // THEN
        assertEquals(bifuel.copy(bifuelLpg = false), without)
    }

    @Test
    fun `given a bifuel when changing the base fuel then only the base fuel changes`() {
        // GIVEN
        val bifuel = Vehicle(bifuelLpg = true, lpgConsumptionL100 = 9.0)

        // WHEN
        val changed = bifuel.withBaseFuel(FuelType.GASOLINE_95_E10)

        // THEN
        assertEquals(bifuel.copy(baseFuel = FuelType.GASOLINE_95_E10), changed)
    }

    @Test
    fun `given a car without LPG when computing the total range then it is the range of its only tank`() {
        // GIVEN: the LPG data keep their defaults but the car has no LPG
        val gasoline = Vehicle(tankLiters = 50, consumptionL100 = 6.0)
        val diesel = Vehicle(tankLiters = 50, consumptionL100 = 5.0, baseFuel = FuelType.DIESEL_A)

        // THEN
        assertEquals(833.33, gasoline.totalRangeKm, 0.01)
        assertEquals(1000.0, diesel.totalRangeKm, 0.01)
    }

    @Test
    fun `given a default bifuel when computing the total range then the gasoline tank is left whole`() {
        // GIVEN: 50 L at 6 L/100 km and 32 L usable LPG at 7.5 L/100 km
        val v = Vehicle(bifuelLpg = true)

        // THEN: 426.7 km on LPG + 833.3 km on the whole gasoline tank
        assertEquals(426.67, v.lpgRangeKm, 0.01)
        assertEquals(1260.0, v.totalRangeKm, 0.01)
    }

    @Test
    fun `given a gasoline bifuel in LPG mode when computing then no gasoline is spent`() {
        val v = Vehicle(consumptionL100 = 6.5, bifuelLpg = true, lpgConsumptionL100 = 9.0)
        assertEquals(0.0, v.baseInLpgModeL100)
        assertEquals(9.0, v.lpgL100)
    }

    @Test
    fun `given a bifuel when asking the consumption for each fuel then LPG uses its own and the rest the base one`() {
        // GIVEN
        val v = Vehicle(consumptionL100 = 6.0, bifuelLpg = true, lpgConsumptionL100 = 7.5)

        // WHEN
        val onLpg = v.consumptionFor(FuelType.LPG)
        val onGasoline = v.consumptionFor(FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(7.5, onLpg)
        assertEquals(6.0, onGasoline)
    }

    @Test
    fun `given a car without LPG when asking the consumption for LPG then it is the base one`() {
        // GIVEN
        val v = Vehicle(consumptionL100 = 6.0, bifuelLpg = false, lpgConsumptionL100 = 7.5)

        // WHEN
        val onLpg = v.consumptionFor(FuelType.LPG)

        // THEN
        assertEquals(6.0, onLpg)
    }

    @Test
    fun `given an LPG tank when asking the usable liters then it is the share that can be filled`() {
        // GIVEN
        val v = Vehicle(bifuelLpg = true, lpgTankLiters = 43)

        // WHEN
        val usable = v.usableLpgLiters

        // THEN
        assertEquals(34.4, usable, 1e-9)
    }
}
