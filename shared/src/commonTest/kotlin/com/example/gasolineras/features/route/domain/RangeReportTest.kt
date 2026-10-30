package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RangeReportTest {

    // 50 L at 6 L/100 km = 833 km of range, 80 % of it = 667 km.
    private val car = Vehicle(tankLiters = 50, consumptionL100 = 6.0)

    private fun station(km: Double) = RouteStation(testStation(), price = 1.5, routeKm = km, detourKm = 0.5)

    private fun legs(vararg stationKm: Double, totalKm: Double): List<LegWithoutStation> =
        legsWithoutStation(stationKm.map(::station), totalKm)

    @Test
    fun `given no legs when reporting then there is no report`() {
        assertNull(rangeReport(emptyList(), FuelType.GASOLINE_95_E5, car))
    }

    @Test
    fun `given no station at all when reporting then it is flagged and warns`() {
        // GIVEN
        val onlyLeg = legs(totalKm = 300.0)

        // WHEN
        val report = assertNotNull(rangeReport(onlyLeg, FuelType.GASOLINE_95_E5, car))

        // THEN
        assertTrue(report.noStationAtAll)
        assertTrue(report.warning)
    }

    @Test
    fun `given short gaps between stations when reporting then there is no warning`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(50.0, 120.0, 300.0, totalKm = 400.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertFalse(report.warning)
        assertTrue(report.dangerous.isEmpty())
        assertEquals(180.0, report.longest.km, 1e-9)
    }

    @Test
    fun `given a gap between two stations over the safe share of the range when reporting then it is dangerous`() {
        // GIVEN: 700 km between the two stations, over 667 km
        val report = assertNotNull(rangeReport(legs(50.0, 750.0, totalKm = 800.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertTrue(report.warning)
        assertEquals(listOf(700.0), report.dangerous.map { it.km })
    }

    @Test
    fun `given a long first leg when reporting then the start and the destination legs are never dangerous`() {
        // GIVEN: 700 km until the first station and 700 km from the last one
        val report = assertNotNull(rangeReport(legs(700.0, 710.0, totalKm = 1410.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertTrue(report.dangerous.isEmpty())
    }

    @Test
    fun `given LPG on a car without LPG when reporting then the range is unknown and nothing is dangerous`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 900.0, totalKm = 950.0), FuelType.LPG, car))

        // THEN
        assertFalse(report.known)
        assertEquals(RangeUnknown.NO_LPG_ON_CAR, report.unknown)
        assertTrue(report.dangerous.isEmpty())
    }

    // Bifuel: 833.3 km on the 50 L gasoline tank + 32 L usable LPG / 7.5 * 100 = 426.7 km = 1260 km in total.
    private val bifuel = Vehicle(bifuelLpg = true, lpgTankLiters = 40, lpgConsumptionL100 = 7.5)

    @Test
    fun `given LPG on a bifuel car when reporting then the total range is the driving range`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.LPG, bifuel))

        // THEN
        assertTrue(report.known)
        assertEquals(1260.0, report.drivingRangeKm, 0.01)
        assertEquals(bifuel.totalRangeKm, report.drivingRangeKm, 1e-9)
    }

    @Test
    fun `given LPG on a bifuel car when reporting then the LPG only range is reported apart`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.LPG, bifuel))

        // THEN
        assertEquals(426.67, assertNotNull(report.lpgOnlyRangeKm), 0.01)
    }

    @Test
    fun `given a 600 km gap on a bifuel car with LPG when reporting then it is not dangerous`() {
        // WHEN: 600 km is over 80 % of the LPG range (341 km) but under 80 % of the total one (1008 km)
        val report = assertNotNull(rangeReport(legs(10.0, 610.0, totalKm = 700.0), FuelType.LPG, bifuel))

        // THEN
        assertTrue(report.dangerous.isEmpty())
        assertFalse(report.warning)
    }

    @Test
    fun `given a 1100 km gap on a bifuel car with LPG when reporting then it is dangerous`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 1110.0, totalKm = 1200.0), FuelType.LPG, bifuel))

        // THEN
        assertEquals(listOf(1100.0), report.dangerous.map { it.km })
    }

    @Test
    fun `given a 162 km gap on a bifuel car with LPG when reporting then the LPG reaches`() {
        // WHEN: the A-2 gap against 426.7 km on LPG alone
        val report = assertNotNull(rangeReport(legs(20.0, 182.0, totalKm = 210.0), FuelType.LPG, bifuel))

        // THEN
        assertNull(report.lpgShortfall)
    }

    @Test
    fun `given a gap longer than the LPG range on a bifuel when reporting then it says the km on gasoline`() {
        // WHEN: 600 km between two LPG stations, 426.7 of them on LPG
        val report = assertNotNull(rangeReport(legs(10.0, 610.0, totalKm = 700.0), FuelType.LPG, bifuel))

        // THEN
        val shortfall = assertNotNull(report.lpgShortfall)
        assertEquals(600.0, shortfall.gap.km, 1e-9)
        assertEquals(173.33, shortfall.gasolineKm, 0.01)
    }

    @Test
    fun `given the base fuel on a bifuel when reporting then there is no LPG shortfall`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 610.0, totalKm = 700.0), FuelType.GASOLINE_95_E5, bifuel))

        // THEN
        assertNull(report.lpgShortfall)
    }

    @Test
    fun `given the base fuel on a bifuel car when reporting then the base tank range is used`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.GASOLINE_95_E5, bifuel))

        // THEN
        assertTrue(report.known)
        assertEquals(833.33, report.drivingRangeKm, 0.01)
        assertNull(report.lpgOnlyRangeKm)
    }

    @Test
    fun `given a fuel sold by the kilo when reporting then the range is unknown with or without bifuel`() {
        listOf(FuelType.CNG, FuelType.LNG, FuelType.HYDROGEN).forEach { fuel ->
            listOf(car, bifuel).forEach { vehicle ->
                // WHEN
                val report = assertNotNull(rangeReport(legs(10.0, 1500.0, totalKm = 1600.0), fuel, vehicle))

                // THEN
                assertFalse(report.known)
                assertEquals(RangeUnknown.SOLD_BY_KILO, report.unknown)
                assertTrue(report.dangerous.isEmpty())
                assertNull(report.lpgOnlyRangeKm)
            }
        }
    }

    @Test
    fun `given LPG on a car without LPG when reporting then there is no LPG only range`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 900.0, totalKm = 950.0), FuelType.LPG, car))

        // THEN
        assertNull(report.lpgOnlyRangeKm)
    }

    @Test
    fun `given only start and destination legs when reporting then the longest is taken among all of them`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(100.0, totalKm = 400.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertEquals(300.0, report.longest.km, 1e-9)
    }

    @Test
    fun `given a car with consumption 0 when reporting then the range is unknown and finite`() {
        // GIVEN
        val noConsumption = Vehicle(tankLiters = 50, consumptionL100 = 0.0)

        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.GASOLINE_95_E5, noConsumption))

        // THEN
        assertEquals(RangeUnknown.NO_CONSUMPTION, report.unknown)
        assertEquals(0.0, report.drivingRangeKm)
        assertEquals(emptyList(), report.dangerous)
    }

    @Test
    fun `given a bifuel with LPG consumption 0 when reporting LPG then the range is unknown`() {
        // GIVEN
        val bifuel = Vehicle(tankLiters = 50, consumptionL100 = 6.0, bifuelLpg = true, lpgConsumptionL100 = 0.0)

        // WHEN
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.LPG, bifuel))

        // THEN
        assertEquals(RangeUnknown.NO_CONSUMPTION, report.unknown)
        assertEquals(0.0, report.drivingRangeKm)
        assertNull(report.lpgOnlyRangeKm)
    }

    @Test
    fun `given a known range when reporting then there is no unknown reason`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(50.0, 120.0, totalKm = 400.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertNull(report.unknown)
    }
}
