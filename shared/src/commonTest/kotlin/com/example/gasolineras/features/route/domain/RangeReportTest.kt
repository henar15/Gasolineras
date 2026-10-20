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
        assertTrue(report.dangerous.isEmpty())
    }

    @Test
    fun `given LPG on a bifuel car when reporting then the LPG range is used`() {
        // GIVEN
        val bifuel = Vehicle(bifuelLpg = true, lpgTankLiters = 40, lpgConsumptionL100 = 8.0)

        // WHEN: the LPG range is 40 L * 80 % / 8 * 100 = 400 km, so 80 % of it is 320 km
        val report = assertNotNull(rangeReport(legs(10.0, 400.0, totalKm = 450.0), FuelType.LPG, bifuel))

        // THEN
        assertTrue(report.known)
        assertEquals(bifuel.lpgRangeKm, report.drivingRangeKm, 1e-9)
        assertEquals(1, report.dangerous.size)
    }

    @Test
    fun `given only start and destination legs when reporting then the longest is taken among all of them`() {
        // WHEN
        val report = assertNotNull(rangeReport(legs(100.0, totalKm = 400.0), FuelType.GASOLINE_95_E5, car))

        // THEN
        assertEquals(300.0, report.longest.km, 1e-9)
    }
}
