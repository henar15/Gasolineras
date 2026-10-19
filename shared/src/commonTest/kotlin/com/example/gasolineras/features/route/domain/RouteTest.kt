package com.example.gasolineras.features.route.domain

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.utils.GeoCoordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteTest {

    private fun station(id: String, lat: Double, lon: Double, lpg: Double? = 0.9) = Station(
        id = id, brandLabel = "G$id", brand = "", address = "", postalCode = "", locality = "",
        municipality = "", province = "", provinceId = "05", municipalityId = "", margin = "", schedule = "",
        latitude = lat, longitude = lon,
        prices = buildMap {
            put(FuelType.GASOLINE_95_E5, 1.5)
            if (lpg != null) put(FuelType.LPG, lpg)
        }
    )

    @Test
    fun `given the Google example polyline when decoding then the points match`() {
        val points = decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, points.size)
        assertEquals(38.5, points[0].lat, 1e-5)
        assertEquals(-120.2, points[0].lon, 1e-5)
        assertEquals(40.7, points[1].lat, 1e-5)
        assertEquals(-126.453, points[2].lon, 1e-5)
    }

    /** Ruta recta hacia el norte por el meridiano -4: ~111 km por grado. */
    private val straightLine = RouteGeometry((0..10).map { GeoCoordinate(40.0 + it * 0.1, -4.0) })

    @Test
    fun `given a station and a route when projecting then km and detour are computed`() {
        assertEquals(111.2, straightLine.totalKm, 0.5)
        // A medio camino y ~1 km al este.
        val p = straightLine.project(40.5, -4.0 + 1.0 / (111.32 * kotlin.math.cos(40.5 * kotlin.math.PI / 180)), 3.0)!!
        assertEquals(55.6, p.routeKm, 0.5)
        assertEquals(1.0, p.detourKm, 0.05)
        assertNull(straightLine.project(40.5, -3.9, 3.0)) // ~8,5 km
    }

    @Test
    fun `given stations along a route when listing then they are filtered by fuel and sorted by km`() {
        val items = listOf(
            station("lejos", 40.5, -3.8),
            station("norte", 40.9, -4.001),
            station("sur", 40.1, -3.999),
            station("singlp", 40.3, -4.0, lpg = null)
        )
        val onRoute = stationsOnRoute(straightLine, items, FuelType.LPG, 2.0)
        assertEquals(listOf("sur", "norte"), onRoute.map { it.station.id })
    }

    @Test
    fun `given a route when splitting into legs then they include origin and destination`() {
        val onRoute = stationsOnRoute(
            straightLine,
            listOf(station("a", 40.1, -4.0), station("b", 40.8, -4.0)),
            FuelType.LPG,
            2.0
        )
        val legs = legsWithoutStation(onRoute, straightLine.totalKm)
        assertEquals(3, legs.size)
        assertNull(legs.first().from)
        assertNull(legs.last().until)
        assertEquals(77.9, legs[1].km, 0.5)
        assertEquals(straightLine.totalKm, legs.sumOf { it.km }, 1e-6)
    }

    @Test
    fun `given no stations when splitting into legs then there is a single leg`() {
        val legs = legsWithoutStation(emptyList(), 300.0)
        assertEquals(1, legs.size)
        assertEquals(300.0, legs.single().km)
    }

    @Test
    fun `given a route when listing provinces then they cover the whole path`() {
        // Avila (05) -> Segovia (40) -> Valladolid (47) aprox.
        val route = RouteGeometry(listOf(GeoCoordinate(40.65, -4.70), GeoCoordinate(40.95, -4.12), GeoCoordinate(41.65, -4.72)))
        val ids = provincesOnRoute(route, 2.0)
        assertTrue(ids.containsAll(setOf("05", "40", "47")))
    }
}
