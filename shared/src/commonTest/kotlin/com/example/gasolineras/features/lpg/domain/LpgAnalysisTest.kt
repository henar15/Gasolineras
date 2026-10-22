package com.example.gasolineras.features.lpg.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LpgAnalysisTest {

    private val madrid = GeoCoordinate(40.4168, -3.7038)
    private val gasolineBifuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5)
    private val dualFuel = Vehicle(bifuelLpg = true, baseFuel = FuelType.DIESEL_A)

    private fun refuel(id: Int, km: Int, liters: Double, fuel: FuelType) = Refuel(
        id = id.toString(), dateMs = id.toLong(), fuel = fuel, liters = liters, pricePerLiter = 1.0, odometerKm = km
    )

    private fun option(price: Double, distanceKm: Double = 0.0) =
        RefuelOption(testStation(prices = mapOf(FuelType.LPG to price)), price, distanceKm)

    // ------------------------------------------------------------------ options

    @Test
    fun `given stations around when listing the options then only those within the radius come nearest first`() {
        // GIVEN
        val near = testStation("near", latitude = 40.4268, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.6))
        val nearer = testStation("nearer", latitude = 40.4188, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.7))
        val far = testStation("far", latitude = 40.9, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.5))

        // WHEN
        val options = lpgOptions(listOf(near, far, nearer), madrid, radiusKm = 10.0, primaryFuel = FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(listOf("nearer", "near"), options.primary.map { it.station.id })
        assertTrue(options.lpg.isEmpty())
    }

    @Test
    fun `given stations without price or coordinates when listing the options then they are skipped`() {
        // GIVEN
        val noCoordinates = testStation("a", latitude = null, longitude = null, prices = mapOf(FuelType.LPG to 0.8))
        val noLpg = testStation("b", prices = mapOf(FuelType.GASOLINE_95_E5 to 1.6))
        val lpg = testStation("c", prices = mapOf(FuelType.LPG to 0.8))

        // WHEN
        val options = lpgOptions(listOf(noCoordinates, noLpg, lpg), madrid, 10.0, FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(listOf("c"), options.lpg.map { it.station.id })
        assertEquals(listOf("b"), options.primary.map { it.station.id })
    }

    // ------------------------------------------------------------- consumptions

    @Test
    fun `given no refuels when choosing the consumptions then the car data is used`() {
        // WHEN
        val result = lpgConsumptions(gasolineBifuel, emptyList(), useReal = true)

        // THEN
        assertEquals(gasolineBifuel.consumptionL100, result.primary)
        assertEquals(gasolineBifuel.lpgL100, result.lpg)
        assertFalse(result.fromRefuels)
        assertFalse(result.realAvailable)
    }

    @Test
    fun `given sparse gasoline refuels of a bifuel when choosing the consumptions then they measure the gasoline burned in LPG mode`() {
        // GIVEN: a car that runs on LPG almost always only burns gasoline to warm up: 12 L in 2000 km
        val refuels = listOf(refuel(2, 3000, 12.0, FuelType.GASOLINE_95_E5), refuel(1, 1000, 40.0, FuelType.GASOLINE_95_E5))

        // WHEN
        val result = lpgConsumptions(gasolineBifuel, refuels, useReal = true)

        // THEN: the 0,6 L/100 km is not what the car burns on gasoline alone: that stays the car data
        assertEquals(gasolineBifuel.consumptionL100, result.primary)
        assertEquals(0.6, result.primaryInLpgMode, 1e-9)
        assertEquals(gasolineBifuel.lpgL100, result.lpg)
        assertTrue(result.fromRefuels)
        assertTrue(result.realAvailable)
    }

    @Test
    fun `given sparse gasoline refuels of a bifuel when analysing then LPG is not penalized with a fake gasoline consumption`() {
        // GIVEN: the same refuels; gasoline 1,60 and LPG 0,85, 6 and 7,5 L/100 km
        val refuels = listOf(refuel(2, 3000, 12.0, FuelType.GASOLINE_95_E5), refuel(1, 1000, 40.0, FuelType.GASOLINE_95_E5))
        val consumptions = lpgConsumptions(gasolineBifuel, refuels, useReal = true)

        // WHEN
        val result = assertIs<LpgAnalysis.Ready>(
            lpgAnalysis(gasolineBifuel, consumptions, LpgOptions(listOf(option(1.6)), listOf(option(0.85))), tripKm = 100)
        )

        // THEN: gasoline 6 x 1,60 = 9,60 against LPG 7,5 x 0,85 + 0,6 x 1,60 = 7,335 (and not 0,6 x 1,60 = 0,96)
        assertEquals(9.6, result.comparison.primaryCost100, 1e-9)
        assertEquals(7.335, result.comparison.lpgCost100, 1e-9)
        assertTrue(result.lpgWins)
    }

    @Test
    fun `given LPG refuels of a bifuel without gasoline ones when choosing the consumptions then only the LPG one is real`() {
        // GIVEN: 30 L of LPG in 400 km
        val refuels = listOf(refuel(2, 1400, 30.0, FuelType.LPG), refuel(1, 1000, 35.0, FuelType.LPG))

        // WHEN
        val result = lpgConsumptions(gasolineBifuel, refuels, useReal = true)

        // THEN
        assertEquals(7.5, result.lpg, 1e-9)
        assertEquals(gasolineBifuel.consumptionL100, result.primary)
        assertEquals(0.0, result.primaryInLpgMode)
        assertTrue(result.fromRefuels)
    }

    @Test
    fun `given real refuels when the real consumption is switched off then the car data is used`() {
        // GIVEN
        val refuels = listOf(refuel(2, 1500, 35.0, FuelType.GASOLINE_95_E5), refuel(1, 1000, 40.0, FuelType.GASOLINE_95_E5))

        // WHEN
        val result = lpgConsumptions(gasolineBifuel, refuels, useReal = false)

        // THEN
        assertEquals(gasolineBifuel.consumptionL100, result.primary)
        assertFalse(result.fromRefuels)
        assertTrue(result.realAvailable)
    }

    @Test
    fun `given a dual fuel diesel when choosing the consumptions then the diesel refuels measure the mixed mode`() {
        // GIVEN: 35 L of diesel in 500 km, driven in mixed mode
        val refuels = listOf(refuel(2, 1500, 35.0, FuelType.DIESEL_A), refuel(1, 1000, 40.0, FuelType.DIESEL_A))

        // WHEN
        val result = lpgConsumptions(dualFuel, refuels, useReal = true)

        // THEN
        assertEquals(dualFuel.consumptionL100, result.primary)
        assertEquals(7.0, result.primaryInLpgMode, 1e-9)
    }

    @Test
    fun `given a gasoline bifuel when choosing the consumptions then the gasoline used in LPG mode is zero`() {
        assertEquals(0.0, lpgConsumptions(gasolineBifuel, emptyList(), useReal = true).primaryInLpgMode)
    }

    // ----------------------------------------------------------------- analysis

    private fun analyse(options: LpgOptions, vehicle: Vehicle = gasolineBifuel, tripKm: Int = 100): LpgAnalysis =
        lpgAnalysis(vehicle, lpgConsumptions(vehicle, emptyList(), useReal = true), options, tripKm)

    @Test
    fun `given no LPG station when analysing then the LPG is reported missing`() {
        val result = analyse(LpgOptions(primary = listOf(option(1.6)), lpg = emptyList()))

        assertEquals(LpgAnalysis.NoStations(lpgMissing = true), result)
    }

    @Test
    fun `given LPG but no station of the base fuel when analysing then the base fuel is reported missing`() {
        val result = analyse(LpgOptions(primary = emptyList(), lpg = listOf(option(0.8))))

        assertEquals(LpgAnalysis.NoStations(lpgMissing = false), result)
    }

    @Test
    fun `given a cheap LPG when analysing then LPG wins and the trip saves with it`() {
        // WHEN
        val result = assertIs<LpgAnalysis.Ready>(analyse(LpgOptions(listOf(option(1.6)), listOf(option(0.8)))))

        // THEN
        assertTrue(result.lpgWins)
        assertFalse(result.primaryWins)
        assertFalse(result.tie)
        assertEquals(TripOutcome.LPG_SAVES, result.tripOutcome)
    }

    @Test
    fun `given an expensive LPG when analysing then the base fuel wins`() {
        val result = assertIs<LpgAnalysis.Ready>(analyse(LpgOptions(listOf(option(1.2)), listOf(option(1.5)))))

        assertTrue(result.primaryWins)
        assertEquals(TripOutcome.PRIMARY_SAVES, result.tripOutcome)
    }

    @Test
    fun `given the same cost per 100 km when analysing then it is a tie and the trip is about the same`() {
        // GIVEN: 6 L/100 at 1,00 = 6,00 and 7,5 L/100 at 0,80 = 6,00, no detour
        val result = assertIs<LpgAnalysis.Ready>(analyse(LpgOptions(listOf(option(1.0)), listOf(option(0.8)))))

        // THEN
        assertTrue(result.tie)
        assertFalse(result.lpgWins)
        assertFalse(result.primaryWins)
        assertEquals(TripOutcome.SAME, result.tripOutcome)
    }

    @Test
    fun `given a trip longer than the LPG range when analysing then the extra LPG stops are counted`() {
        // GIVEN: range = 40 L * 80 % / 7,5 * 100 = 426,7 km; a 1000 km trip needs ceil(1000 / 384) - 1 = 2 stops
        val result = assertIs<LpgAnalysis.Ready>(
            analyse(LpgOptions(listOf(option(1.6)), listOf(option(0.8))), tripKm = 1000)
        )

        // THEN
        assertEquals(2, result.extraLpgStops)
    }

    @Test
    fun `given a trip longer than the LPG range when analysing then the rest of it is driven on the base fuel`() {
        // GIVEN: usable LPG range 40 L * 80 % / 7,5 * 100 = 426,7 km, of which 90 % = 384 km; gasoline 1,60, LPG 0,80
        // WHEN
        val result = assertIs<LpgAnalysis.Ready>(
            analyse(LpgOptions(listOf(option(1.6)), listOf(option(0.8))), tripKm = 1000)
        )

        // THEN: 384 km at 6,00 EUR/100 km on LPG and the other 616 km at 9,60 EUR/100 km on gasoline
        assertEquals(384 * 0.06 + 616 * 0.096, result.tripCostFallingBack, 1e-9)
        assertEquals(96.0 - (384 * 0.06 + 616 * 0.096), result.tripSavingsFallingBack, 1e-9)
        // and it is cheaper than gasoline all the way, but dearer than LPG all the way (which needs the stops)
        assertTrue(result.tripCostFallingBack < result.comparison.primaryTripCost)
        assertTrue(result.tripCostFallingBack > result.comparison.lpgTripCost)
    }

    @Test
    fun `given a trip within the LPG range when analysing then falling back costs the same as LPG all the way`() {
        val result = assertIs<LpgAnalysis.Ready>(
            analyse(LpgOptions(listOf(option(1.6)), listOf(option(0.8))), tripKm = 100)
        )

        assertEquals(result.comparison.lpgTripCost, result.tripCostFallingBack, 1e-9)
    }

    @Test
    fun `given a short trip when analysing then no extra LPG stop is needed`() {
        val result = assertIs<LpgAnalysis.Ready>(analyse(LpgOptions(listOf(option(1.6)), listOf(option(0.8))), tripKm = 100))

        assertNull(result.extraLpgStops)
    }

    @Test
    fun `given two LPG stations when analysing then the best is the cheapest counting the detour`() {
        // GIVEN: the cheaper one is so far away that the detour makes it worse
        val near = option(0.80, distanceKm = 1.0)
        val far = option(0.78, distanceKm = 60.0)

        // WHEN
        val result = assertIs<LpgAnalysis.Ready>(analyse(LpgOptions(listOf(option(1.6)), listOf(far, near))))

        // THEN
        assertEquals(near, result.bestLpg)
    }
}
