package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.PriceBands
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.testing.testStation
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteStretchesTest {

    /** Cheap at 1.52 or less, expensive at 1.60 or more. */
    private val bands = PriceBands(cheap = 1.52, expensive = 1.60)

    private fun at(km: Double, price: Double) = RouteStation(testStation(id = "s$km"), price, km, detourKm = 0.5)

    @Test
    fun `given stations of three levels when splitting then each level is a stretch with its cheapest price`() {
        // GIVEN: the Madrid-Toledo prototype
        val pinto = at(21.0, 1.519)
        val illescas = at(38.0, 1.529)
        val esquivias = at(51.0, 1.569)
        val olias = at(62.0, 1.679)

        // WHEN
        val stretches = routeStretches(listOf(pinto, illescas, esquivias, olias), totalKm = 72.0, bands)

        // THEN: the limits fall halfway between the last station of one and the first of the next
        assertEquals(
            listOf(
                RouteStretch.Priced(0.0, 29.5, PriceLevel.CHEAP, listOf(pinto), fromPrice = 1.519),
                RouteStretch.Priced(29.5, 56.5, PriceLevel.NORMAL, listOf(illescas, esquivias), fromPrice = 1.529),
                RouteStretch.Priced(56.5, 72.0, PriceLevel.EXPENSIVE, listOf(olias), fromPrice = 1.679)
            ),
            stretches
        )
    }

    @Test
    fun `given a single station when splitting then the whole route is its stretch`() {
        // GIVEN
        val only = at(10.0, 1.55)

        // WHEN
        val stretches = routeStretches(listOf(only), totalKm = 20.0, bands)

        // THEN
        assertEquals(listOf(RouteStretch.Priced(0.0, 20.0, PriceLevel.NORMAL, listOf(only), 1.55)), stretches)
    }

    @Test
    fun `given a 162 km gap between two stations when splitting then the gap is a stretch of its own`() {
        // GIVEN: the A-2 with LPG
        val guadalajara = at(20.0, 0.95)
        val calatayud = at(182.0, 0.95)

        // WHEN
        val stretches = routeStretches(listOf(guadalajara, calatayud), totalKm = 210.0, bands)

        // THEN: the stations on each side keep their own stretch
        assertEquals(
            listOf(
                RouteStretch.Priced(0.0, 20.0, PriceLevel.CHEAP, listOf(guadalajara), 0.95),
                RouteStretch.NoStation(20.0, 182.0),
                RouteStretch.Priced(182.0, 210.0, PriceLevel.CHEAP, listOf(calatayud), 0.95)
            ),
            stretches
        )
    }

    @Test
    fun `given long legs at the start and at the end when splitting then they are gaps too`() {
        // GIVEN
        val middle = at(50.0, 1.55)

        // WHEN
        val stretches = routeStretches(listOf(middle), totalKm = 100.0, bands)

        // THEN
        assertEquals(
            listOf(
                RouteStretch.NoStation(0.0, 50.0),
                RouteStretch.Priced(50.0, 50.0, PriceLevel.NORMAL, listOf(middle), 1.55),
                RouteStretch.NoStation(50.0, 100.0)
            ),
            stretches
        )
    }

    @Test
    fun `given a route without stations when splitting then it is one gap`() {
        assertEquals(listOf(RouteStretch.NoStation(0.0, 80.0)), routeStretches(emptyList(), totalKm = 80.0, bands))
    }

    @Test
    fun `given a gap stretch when reading its length then it is the km without stations`() {
        assertEquals(162.0, RouteStretch.NoStation(40.0, 202.0).km)
    }
}
