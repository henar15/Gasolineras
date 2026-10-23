package com.example.gasolineras.features.lpg.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.domain.differenceByWeekday
import com.example.gasolineras.core.domain.estimatedRangeKm
import com.example.gasolineras.core.domain.realConsumption
import com.example.gasolineras.core.domain.realCost
import com.example.gasolineras.testing.testStation
import com.example.gasolineras.core.domain.spendByMonth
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
    fun `given usual prices when comparing then LPG pays off`() {
        val c = compareBifuel(
            primaryPrice = 1.50, primaryConsumption = 6.0, primaryDistanceKm = 0.0, primaryRangeKm = 800.0,
            lpgPrice = 0.90, lpgConsumption = 7.5, lpgDistanceKm = 0.0, lpgRangeKm = 400.0,
            tripKm = 300.0
        )
        assertEquals(9.0, c.primaryCost100, 1e-9)
        assertEquals(6.75, c.lpgCost100, 1e-9)
        assertEquals(BifuelFuel.LPG, c.worthIt)
        assertEquals(1.20, c.lpgPriceLimit, 1e-9)
        assertEquals(6.75, c.tripSavings, 1e-9)
    }

    @Test
    fun `given a detour to an LPG station when comparing then the detour penalizes it`() {
        val near = compareBifuel(1.5, 6.0, 0.0, 800.0, 0.9, 7.5, 0.0, 400.0, 100.0)
        val farAway = compareBifuel(1.5, 6.0, 0.0, 800.0, 0.9, 7.5, 40.0, 400.0, 100.0)
        assertTrue(farAway.lpgCost100 > near.lpgCost100)
        // 80 km round trip × 1,3 (road factor) spread over 400 km: +26 %.
        assertEquals(near.lpgCost100 * 1.26, farAway.lpgCost100, 1e-9)
    }

    @Test
    fun `given diesel dual fuel when summing then diesel and LPG are added`() {
        // Diesel at 1.45 burning 6 L; in LPG mode: 4.5 L of diesel + 3 L of LPG at 0.90.
        val c = compareBifuel(1.45, 6.0, 0.0, 900.0, 0.90, 3.0, 0.0, 1000.0, 100.0, primaryConsumptionInLpgMode = 4.5)
        assertEquals(8.70, c.primaryCost100, 1e-9)
        assertEquals(6.525 + 2.70, c.lpgCost100, 1e-9)
        // 9.225 versus 8.70: with these prices the dual-fuel does not pay off.
        assertEquals(BifuelFuel.PRIMARY, c.worthIt)
        // Saves 1.5 L of diesel (2.175 EUR) with 3 L of LPG: it pays off below 0.725 EUR/L.
        assertEquals(0.725, c.lpgPriceLimit, 1e-9)
    }

    @Test
    fun `given dual fuel with energy substitution when comparing then it comes out cheaper`() {
        // Real case: diesel A at 1.792, LPG at 1.099, 6.5 L/100 km and LPG replaces 30 %.
        val v = Vehicle(consumptionL100 = 6.5, bifuelLpg = true, baseFuel = FuelType.DIESEL_A)
        assertEquals(4.55, v.baseInLpgModeL100, 1e-9)
        assertEquals(2.73, v.lpgL100, 1e-9) // 1.95 L of diesel replaced x 1.4
        val c = compareBifuel(
            primaryPrice = 1.792, primaryConsumption = v.consumptionL100, primaryDistanceKm = 0.0,
            primaryRangeKm = 900.0, lpgPrice = 1.099, lpgConsumption = v.lpgL100, lpgDistanceKm = 0.0,
            lpgRangeKm = v.lpgRangeKm, tripKm = 100.0, primaryConsumptionInLpgMode = v.baseInLpgModeL100
        )
        assertEquals(BifuelFuel.LPG, c.worthIt)
        assertEquals(11.648, c.primaryCost100, 1e-9)
        assertEquals(4.55 * 1.792 + 2.73 * 1.099, c.lpgCost100, 1e-9)
        // It pays off while LPG is below 1.792 / 1.4 = 1.28 EUR/L.
        assertEquals(1.28, c.lpgPriceLimit, 1e-9)
    }

    @Test
    fun `given a gasoline bifuel when computing the total range then the two tanks add up`() {
        // GIVEN: Dacia Hybrid-G 150 data: 50 L of gasoline at 5,5 and 50 L of LPG (40 L usable) at 7,1; Dacia declares
        // 1.500 km WLTP for the Duster
        val v = Vehicle(tankLiters = 50, consumptionL100 = 5.5, bifuelLpg = true, lpgTankLiters = 50, lpgConsumptionL100 = 7.1)

        // THEN: 909 km on gasoline + 563 km on LPG
        assertEquals(909.09, v.primaryRangeKm, 0.01)
        assertEquals(563.38, v.lpgRangeKm, 0.01)
        assertEquals(1472.47, v.totalRangeKm, 0.01)
    }

    @Test
    fun `given a dual fuel whose diesel lasts longer than the LPG when computing the total range then it ends on diesel`() {
        // GIVEN: 20 L of LPG (16 usable) at 2,73 L/100 km lasts 586 km, burning 4,55 L/100 km of diesel meanwhile
        val v = Vehicle(
            tankLiters = 50, consumptionL100 = 6.5, bifuelLpg = true, baseFuel = FuelType.DIESEL_A, lpgTankLiters = 20
        )

        // THEN: the 23,3 L of diesel left (50 - 26,7) give 359 km more
        assertEquals(945.05, v.totalRangeKm, 0.01)
    }

    @Test
    fun `given a dual fuel whose diesel runs out before the LPG when computing the total range then diesel is the limit`() {
        // GIVEN: 40 L of LPG (32 usable) would last 1.172 km, but the diesel burned along with it lasts 50 / 4,55 L
        val v = Vehicle(tankLiters = 50, consumptionL100 = 6.5, bifuelLpg = true, baseFuel = FuelType.DIESEL_A)

        // THEN
        assertEquals(1098.90, v.totalRangeKm, 0.01)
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

    @Test
    fun `given an option and a detour when computing the fill up cost then it is the real cost with road distance`() {
        // GIVEN
        val option = RefuelOption(testStation(id = "a"), price = 1.0, distanceKm = 10.0)

        // WHEN
        val cost = fillUpCost(option, liters = 40.0, consumptionL100 = 6.0)

        // THEN
        assertEquals(realCost(1.0, 10.0, 40.0, 6.0), cost, 1e-9)
    }

    @Test
    fun `given an option without distance when computing the fill up cost then there is no detour`() {
        // GIVEN
        val option = RefuelOption(testStation(id = "a"), price = 1.0, distanceKm = null)

        // WHEN
        val cost = fillUpCost(option, liters = 40.0, consumptionL100 = 6.0)

        // THEN
        assertEquals(40.0, cost, 1e-9)
    }

    @Test
    fun `given a detour to an LPG station when comparing then the detour counts with road distance`() {
        // WHEN
        val c = compareBifuel(1.5, 6.0, 0.0, 800.0, 0.9, 7.5, 40.0, 400.0, 100.0)

        // THEN
        // 0,9 × 7,5 = 6,75 € per 100 km + 0,0675 €/km × 40 km × 2 × 1,3 spread over 400 km (× 100)
        assertEquals(6.75 + 0.0675 * 40 * 2 * 1.3 / 400 * 100, c.lpgCost100, 1e-9)
    }
}
