package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BestStopTest {

    private val car = Vehicle(tankLiters = 50, consumptionL100 = 6.0)

    private fun stop(id: String, price: Double, detourKm: Double, km: Double = 10.0) =
        RouteStation(testStation(id = id), price, routeKm = km, detourKm = detourKm)

    @Test
    fun `given a cheaper station far from the road when choosing then the one on the road wins`() {
        // GIVEN: 35 L at 1.50 plus 8 km away (54.37 EUR) against 35 L at 1.53 on the road (53.60 EUR)
        val far = stop("far", price = 1.50, detourKm = 8.0)
        val onRoad = stop("road", price = 1.53, detourKm = 0.2)

        // WHEN
        val best = bestStop(listOf(far, onRoad), car, FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(onRoad, best)
    }

    @Test
    fun `given a small detour when choosing then the cheaper station still wins`() {
        // GIVEN
        val cheaper = stop("cheap", price = 1.45, detourKm = 1.0)
        val onRoad = stop("road", price = 1.53, detourKm = 0.0)

        // WHEN
        val best = bestStop(listOf(onRoad, cheaper), car, FuelType.GASOLINE_95_E5)

        // THEN
        assertEquals(cheaper, best)
    }

    @Test
    fun `given a fuel sold by the kilo when choosing then the lowest price wins`() {
        // GIVEN
        val far = stop("far", price = 1.80, detourKm = 8.0)
        val near = stop("near", price = 1.90, detourKm = 0.0)

        // WHEN
        val best = bestStop(listOf(near, far), car, FuelType.CNG)

        // THEN
        assertEquals(far, best)
    }

    @Test
    fun `given no stations when choosing then there is no best stop`() {
        assertNull(bestStop(emptyList(), car, FuelType.GASOLINE_95_E5))
    }
}
