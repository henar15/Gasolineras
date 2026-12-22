package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.features.explore.domain.PriceGroup
import com.example.gasolineras.testing.testStation
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.features.explore.domain.Distances
import com.example.gasolineras.features.explore.domain.computeDistances

class BuildUiStateTest {

    // Madrid, Puerta del Sol. 0.01 degrees of latitude ~ 1.11 km.
    private val sun = LocationState.Available(40.4168, -3.7038)

    private fun station(id: String, price: Double, dLat: Double) = Station(
        id = id, brandLabel = "G$id", brand = "OTRAS", address = "", postalCode = "28001", provinceId = "28", municipalityId = "4354", margin = "D",
        locality = "Madrid", municipality = "Madrid", province = "Madrid", schedule = "",
        latitude = sun.latitude + dLat, longitude = sun.longitude,
        prices = mapOf(FuelType.GASOLINE_95_E5 to price)
    )

    private val data = Data(
        stations = listOf(
            station("cerca-cara", 1.70, 0.01),   // ~1,1 km
            station("media", 1.60, 0.05),        // ~5,6 km
            station("lejos-barata", 1.50, 0.11)  // ~12,2 km
        )
    )

    @Test
    fun `given no position when building the state then there is no search position and price is the shown order`() {
        // GIVEN
        val filters = Filters(sortOrder = SortOrder.BEST)

        // WHEN
        val state = buildUiState(data, filters, LocationState.Denied, typicalLiters = LITERS, now = NOW)

        // THEN
        assertEquals(false, state.hasSearchPosition)
        assertEquals(SortOrder.PRICE, state.shownSortOrder)
        assertEquals(SortOrder.BEST, state.filters.sortOrder)
    }

    @Test
    fun `given a position when building the state then the shown order is the chosen one`() {
        // GIVEN
        val filters = Filters(sortOrder = SortOrder.DISTANCE)

        // WHEN
        val state = buildUiState(data, filters, sun, typicalLiters = LITERS, now = NOW)

        // THEN
        assertEquals(true, state.hasSearchPosition)
        assertEquals(SortOrder.DISTANCE, state.shownSortOrder)
    }

    @Test
    fun `given a radius when building the state then farther stations are excluded`() {
        val state = buildUiState(data, Filters(radiusKm = 10), sun, typicalLiters = LITERS, now = NOW)
        assertEquals(listOf("media", "cerca-cara"), state.results.map { it.station.id })
    }

    @Test
    fun `given the distance order when building the state then stations are sorted by distance`() {
        val state = buildUiState(data, Filters(radiusKm = null, sortOrder = SortOrder.DISTANCE), sun, typicalLiters = LITERS, now = NOW)
        assertEquals(listOf("cerca-cara", "media", "lejos-barata"), state.results.map { it.station.id })
    }

    @Test
    fun `given no location when building the state then price order applies and there is no radius`() {
        val state = buildUiState(data, Filters(sortOrder = SortOrder.DISTANCE), LocationState.Denied, typicalLiters = LITERS, now = NOW)
        assertEquals(listOf("lejos-barata", "media", "cerca-cara"), state.results.map { it.station.id })
    }

    @Test
    fun `given distances from another position when building the state then they are ignored`() {
        val other = LocationState.Available(0.0, 0.0)
        val stale = computeDistances(data.stations, other)
        val state = buildUiState(data, Filters(radiusKm = 10), sun, stale, LITERS, NOW)
        assertEquals(2, state.results.size)
    }

    @Test
    fun `given distances from another equal-size station list when building then they are ignored`() {
        val differentStations = data.stations.map { it.copy(latitude = 0.0, longitude = 0.0) }
        val stale = computeDistances(differentStations, sun)
        val state = buildUiState(data, Filters(radiusKm = 10), sun, stale, LITERS, NOW)
        assertEquals(2, state.results.size)
    }

    @Test
    fun `given results when building the state then the minimum price is the lowest`() {
        // cheapPrice is the 25th percentile (for coloring); the header needs the real minimum.
        val several = Data(
            stations = listOf(
                station("a", 1.739, 0.01),
                station("b", 1.659, 0.02),
                station("c", 1.800, 0.03),
                station("d", 1.750, 0.04),
                station("e", 1.700, 0.05)
            )
        )
        val state = buildUiState(several, Filters(radiusKm = null), sun, typicalLiters = LITERS, now = NOW)
        assertEquals(1.659, state.minPrice)
    }

    @Test
    fun `given no results when building the state then there is no minimum price`() {
        val state = buildUiState(Data(stations = emptyList()), Filters(), sun, typicalLiters = LITERS, now = NOW)
        assertNull(state.minPrice)
    }

    @Test
    fun `given tied prices when building the state by price then the ties are groups`() {
        // GIVEN
        val tied = Data(
            stations = listOf(
                station("a", 1.599, 0.01),
                station("b", 1.599, 0.02),
                station("c", 1.700, 0.03)
            )
        )

        // WHEN
        val state = buildUiState(
            tied, Filters(radiusKm = null, sortOrder = SortOrder.PRICE), sun, typicalLiters = LITERS, now = NOW
        )

        // THEN
        assertEquals(listOf(PriceGroup(from = 0, size = 2, price = 1.599)), state.priceGroups)
    }

    @Test
    fun `given tied prices when building the state in the best order then there are no groups`() {
        val tied = Data(stations = listOf(station("a", 1.599, 0.01), station("b", 1.599, 0.02)))
        val state = buildUiState(
            tied, Filters(radiusKm = null, sortOrder = SortOrder.BEST), sun, typicalLiters = LITERS, now = NOW
        )
        assertTrue(state.priceGroups.isEmpty())
    }

    @Test
    fun `given results when building the state then the zone ranks their prices`() {
        val state = buildUiState(data, Filters(radiusKm = null), sun, typicalLiters = LITERS, now = NOW)
        assertEquals(PriceWord.CHEAPEST, state.zone.positionOf(1.50)?.word)
        assertEquals(3, state.zone.positionOf(1.50)?.total)
    }

    @Test
    fun `given a selected fuel when building the state then it includes the provincial averages map`() {
        val g1 = station("1", 1.40, 0.01)
        val g2 = station("2", 1.60, 0.02)
        val state = buildUiState(
            Data(stations = listOf(g1, g2)),
            Filters(fuel = FuelType.GASOLINE_95_E5),
            LocationState.Unknown,
            typicalLiters = LITERS,
            now = NOW
        )
        val average28 = state.provincialAverages["28"]
        assertNotNull(average28)
        assertEquals(1.50, average28.average, 0.001)
    }

    // ------------------------------------------------ Best order, reference, savings and closed ones

    private data class StationEntry(val g: Station, val km: Double?)

    /** [km] null = no coordinates. The closed ones have a schedule that does not open at [NOW] (Tuesday 13:00). */
    private fun stationItem(id: String, price: Double, km: Double?, closed: Boolean = false) = StationEntry(
        testStation(
            id = id,
            schedule = if (closed) "L-D: 06:00-07:00" else "L-D: 24H",
            latitude = if (km == null) null else sun.latitude,
            longitude = if (km == null) null else sun.longitude,
            prices = mapOf(FuelType.GASOLINE_95_E5 to price)
        ),
        km
    )

    /** With location and hand-made [Distances]: the distance of each station is exactly its km. */
    private fun build(sortOrder: SortOrder, stations: List<StationEntry>): ExploreUiState {
        val d = Data(stations = stations.map { it.g })
        val dist = Distances(sun, DoubleArray(stations.size) { stations[it].km ?: Double.NaN })
        return buildUiState(d, Filters(sortOrder = sortOrder, radiusKm = null), sun, dist, LITERS, NOW)
    }

    private fun buildWithoutLocation(sortOrder: SortOrder, stations: List<StationEntry>): ExploreUiState =
        buildUiState(
            Data(stations = stations.map { it.g }),
            Filters(sortOrder = sortOrder, radiusKm = null),
            LocationState.Denied,
            typicalLiters = LITERS,
            now = NOW
        )

    @Test
    fun `given best order when a far station is one cent cheaper then the near one is preferred`() {
        // A: 1.700 at 0.5 km; B: 1.690 at 9.8 km. Cheap puts B first; Best puts A.
        val s = build(sortOrder = SortOrder.BEST, stations = listOf(stationItem("A", 1.700, 0.5), stationItem("B", 1.690, 9.8)))
        assertEquals(listOf("A", "B"), s.results.map { it.station.id })
    }

    @Test
    fun `given closed stations when sorting then they go last in the three orders`() {
        SortOrder.entries.forEach { o ->
            val s = build(sortOrder = o, stations = listOf(stationItem("C", 1.50, 0.2, closed = true), stationItem("A", 1.70, 1.0), stationItem("B", 1.80, 2.0)))
            assertEquals("C", s.results.last().station.id, "orden $o")
            assertTrue(s.results.last().closed, "orden $o")
        }
    }

    @Test
    fun `given stations when picking the reference then it is the nearest open one with null savings`() {
        val s = build(sortOrder = SortOrder.BEST, stations = listOf(stationItem("C", 1.50, 0.2, closed = true), stationItem("A", 1.70, 1.0), stationItem("B", 1.60, 2.0)))
        val a = s.results.first { it.station.id == "A" }
        assertTrue(a.isReference); assertNull(a.savings)
        assertTrue((s.results.first { it.station.id == "B" }.savings ?: 0.0) > 0.0)
    }

    @Test
    fun `given no location when sorting then price order applies and savings are missing`() {
        val s = buildWithoutLocation(sortOrder = SortOrder.BEST, stations = listOf(stationItem("A", 1.80, null), stationItem("B", 1.60, null)))
        assertEquals(listOf("B", "A"), s.results.map { it.station.id })
        assertTrue(s.results.all { it.savings == null && !it.isReference })
    }

    @Test
    fun `given stations with schedules when building state then opening status is cached on each item`() {
        // GIVEN: NOW is Tuesday 13:00
        val open24 = testStation(
            id = "24h", schedule = "L-D: 24H", latitude = sun.latitude, longitude = sun.longitude,
            prices = mapOf(FuelType.GASOLINE_95_E5 to 1.50)
        )
        val openNow = testStation(
            id = "open", schedule = "L-D: 08:00-22:00", latitude = sun.latitude, longitude = sun.longitude,
            prices = mapOf(FuelType.GASOLINE_95_E5 to 1.60)
        )
        val closedNow = testStation(
            id = "closed", schedule = "L-D: 06:00-07:00", latitude = sun.latitude, longitude = sun.longitude,
            prices = mapOf(FuelType.GASOLINE_95_E5 to 1.40)
        )

        // WHEN
        val state = buildUiState(
            Data(stations = listOf(open24, openNow, closedNow)),
            Filters(sortOrder = SortOrder.PRICE, radiusKm = null),
            sun,
            typicalLiters = LITERS,
            now = NOW
        )

        // THEN
        val byId = state.results.associateBy { it.station.id }
        assertEquals(OpeningStatus.Open24h, byId.getValue("24h").openingStatus)
        assertEquals(OpeningStatus.Open(closesAtMinute = 22 * 60), byId.getValue("open").openingStatus)
        assertTrue(byId.getValue("closed").openingStatus is OpeningStatus.Closed)
    }

    private companion object {
        const val LITERS = 35.0
        /** Tuesday 13/10/2026 at 13:00. */
        val NOW = LocalDateTime(2026, 10, 13, 13, 0)
    }
}
