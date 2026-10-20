package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.platform.LocationResult
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeRoutePlanner
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.SeededRepository
import com.example.gasolineras.testing.testStation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.features.explore.domain.AreaDescription

/**
 * Characterizes what ExploreViewModel does today (Phase 4 safety net): the tests freeze current behavior so the later
 * split of the ViewModel cannot change it unnoticed. Every station is open 24 h and the clock is fixed, so nothing
 * depends on the time of day.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelCharacterizationTest {

    private val main = MainDispatcherHelper()
    private var seeded: SeededRepository? = null
    private val created = mutableListOf<ExploreViewModel>()

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() {
        // Nothing clears a ViewModel in a test: cancel its scope so it cannot touch the deleted cache afterwards.
        created.forEach { it.viewModelScope.cancel() }
        main.tearDown()
        seeded?.close()
    }

    // Madrid centre. B, C and F are 3, 8 and 2 km north; D is 40 km away (outside the default 10 km radius).
    private val madrid = LocationResult.Ok(40.4168, -3.7038)
    private val noon = LocalDateTime(2026, 10, 19, 12, 0)

    private fun station(
        id: String,
        northKm: Double,
        price: Double,
        brand: String = "OTRAS",
        fuel: FuelType = FuelType.GASOLINE_95_E5
    ): Station = testStation(
        id = id,
        brandLabel = if (brand == "OTRAS") "ROTULO $id" else "$brand $id",
        brand = brand,
        schedule = "L-D: 24H",
        latitude = 40.4168 + northKm / 111.0,
        longitude = -3.7038,
        prices = mapOf(fuel to price)
    )

    private val stations = listOf(
        station("A", northKm = 0.0, price = 1.90),
        station("B", northKm = 3.0, price = 1.70),
        station("C", northKm = 8.0, price = 1.50),
        station("D", northKm = 40.0, price = 1.40),
        station("E", northKm = 1.0, price = 1.60, fuel = FuelType.DIESEL_A),
        station("F", northKm = 2.0, price = 1.75, brand = "REPSOL")
    )

    private fun TestScope.viewModel(data: List<Station> = stations): ExploreViewModel {
        val repo = SeededRepository(data).also { seeded = it }
        return ExploreViewModel(
            repository = repo.repository,
            planner = FakeRoutePlanner(),
            calculation = StandardTestDispatcher(main.scheduler),
            clock = FakeClock(noon.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds())
        ).also { created += it }
    }

    private suspend fun ExploreViewModel.settled(
        condition: (ExploreUiState) -> Boolean = { true }
    ): ExploreUiState = uiState.first { !it.loading && !it.updating && it.date.isNotEmpty() && condition(it) }

    private fun ExploreUiState.ids(): List<String> = results.map { it.station.id }

    @Test
    fun `given a fresh cache when the location arrives then it lists the stations inside the default radius`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.onLocationResult(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(setOf("A", "B", "C", "F"), state.ids().toSet())
            assertEquals("19/10/2026 10:00:00", state.date)
            assertEquals(LocationState.Available(40.4168, -3.7038), state.location)
            assertNull(state.error)
        }

    @Test
    fun `given the default best order when listing then the cheapest real cost comes first`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.onLocationResult(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(SortOrder.BEST, state.filters.sortOrder)
            assertTrue(state.results.all { it.realCost != null })
            assertEquals(state.results.sortedBy { it.realCost }.map { it.station.id }, state.ids())
            assertEquals(1, state.results.count { it.isReference })
        }

    @Test
    fun `given the price order when listing then stations are sorted by price ascending`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onSortOrderChange(SortOrder.PRICE)

            vm.onLocationResult(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(listOf("C", "B", "F", "A"), state.ids())
        }

    @Test
    fun `given the distance order when listing then stations are sorted by distance ascending`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onSortOrderChange(SortOrder.DISTANCE)

            vm.onLocationResult(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(listOf("A", "F", "B", "C"), state.ids())
            assertNotNull(state.results.first().distanceKm)
        }

    @Test
    fun `given no radius limit when listing then far stations are included`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onRadiusChange(null)

        vm.onLocationResult(madrid)
        advanceUntilIdle()
        val state = vm.settled { it.results.isNotEmpty() }

        assertEquals(setOf("A", "B", "C", "D", "F"), state.ids().toSet())
    }

    @Test
    fun `given another fuel when listing then only stations selling it appear`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onFuelChange(FuelType.DIESEL_A)

        vm.onLocationResult(madrid)
        advanceUntilIdle()
        val state = vm.settled { it.results.isNotEmpty() }

        assertEquals(listOf("E"), state.ids())
        assertEquals(1.60, state.results.single().price)
    }

    @Test
    fun `given a maximum price when listing then dearer stations are dropped and the filter counts as active`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onMaxPriceChange(1.72)

            vm.onLocationResult(madrid)
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(setOf("B", "C"), state.ids().toSet())
            assertEquals(1, state.activeFilters)
        }

    @Test
    fun `given a brand filter when listing then only that brand appears`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onBrandToggle("REPSOL")

        vm.onLocationResult(madrid)
        advanceUntilIdle()
        val state = vm.settled { it.results.isNotEmpty() }

        assertEquals(listOf("F"), state.ids())
        assertTrue("REPSOL" in state.availableBrands)
    }

    @Test
    fun `given a text search when the debounce passes then the radius is ignored and the whole country is searched`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onLocationResult(madrid)
            advanceUntilIdle()
            vm.settled { it.results.isNotEmpty() }

            vm.onSearchChange("rotulo d")
            advanceUntilIdle()
            val state = vm.settled { it.filters.search == "rotulo d" && it.scope == AreaDescription.WholeCountry }

            assertEquals(listOf("D"), state.ids())
            assertEquals(AreaDescription.WholeCountry, state.scope)
        }

    @Test
    fun `given the location is still unknown when waiting then nothing is loaded yet`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            advanceUntilIdle()
            val state = vm.uiState.value

            assertTrue(state.loading)
            assertTrue(state.results.isEmpty())
            assertEquals(LocationState.Unknown, state.location)
        }

    @Test
    fun `given the location is denied when listing then the whole country loads sorted by price without distances`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onSortOrderChange(SortOrder.DISTANCE)

            vm.onLocationResult(LocationResult.PermissionDenied)
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(LocationState.Denied, state.location)
            assertEquals(AreaDescription.WholeCountry, state.scope)
            assertEquals(listOf("D", "C", "B", "F", "A"), state.ids())
            assertTrue(state.results.all { it.distanceKm == null })
        }

    @Test
    fun `given active filters when clearing them then fuel and order stay and the rest resets`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onLocationResult(LocationResult.PermissionDenied)
            vm.onFuelChange(FuelType.GASOLINE_95_E10)
            vm.onSortOrderChange(SortOrder.PRICE)
            vm.onMaxPriceChange(1.0)
            vm.onOnly24hChange(true)
            vm.onBrandToggle("REPSOL")
            vm.onSearchChange("algo")

            vm.clearFilters()
            advanceUntilIdle()
            val state = vm.settled()

            assertEquals(FuelType.GASOLINE_95_E10, state.filters.fuel)
            assertEquals(SortOrder.PRICE, state.filters.sortOrder)
            assertNull(state.filters.maxPrice)
            assertEquals(false, state.filters.only24h)
            assertEquals(emptySet(), state.filters.brands)
            assertEquals("", state.filters.search)
            assertEquals(Vehicle(), state.filters.vehicle)
        }

    @Test
    fun `given loaded data when asking for a station id then it is found and unknown ids are not`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onLocationResult(madrid)
            advanceUntilIdle()
            vm.settled { it.results.isNotEmpty() }

            assertEquals("B", vm.stationById("B")?.id)
            assertNull(vm.stationById("no-such-id"))
        }

    @Test
    fun `given fewer than three samples in a province when asking for the average then there is none`() =
        runTest(main.testDispatcher) {
            val vm = viewModel(stations.take(2))
            vm.onLocationResult(madrid)
            advanceUntilIdle()
            vm.settled { it.results.isNotEmpty() }

            assertNull(vm.provinceAverage("MADRID", FuelType.GASOLINE_95_E5))
        }

    @Test
    fun `given three samples in a province when asking for the average then it is their mean`() =
        runTest(main.testDispatcher) {
            val vm = viewModel(stations.take(3))
            vm.onLocationResult(madrid)
            advanceUntilIdle()
            vm.settled { it.results.isNotEmpty() }

            val average = assertNotNull(vm.provinceAverage("MADRID", FuelType.GASOLINE_95_E5))
            assertEquals(3, average.samples)
            assertEquals((1.90 + 1.70 + 1.50) / 3, average.average, 1e-9)
        }

    private val profile = initialProfile(Vehicle(), "p1").let {
        it.copy(search = SearchPreferences(FuelType.DIESEL_A, SortOrder.PRICE, radiusKm = 25, brands = setOf("REPSOL")))
    }

    @Test
    fun `given the first profile sync when applying it then filters come from the profile and the reset counter rises`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.syncProfile(profile)
            val state = vm.uiState.first { it.filters.fuel == FuelType.DIESEL_A }

            assertEquals(SortOrder.PRICE, state.filters.sortOrder)
            assertEquals(25, state.filters.radiusKm)
            assertEquals(setOf("REPSOL"), state.filters.brands)
            assertEquals(1, vm.resets.value)
        }

    @Test
    fun `given an applied profile when only its vehicle changes then the exploration is kept`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.syncProfile(profile)
            vm.onSearchChange("centro")
            vm.uiState.first { it.filters.search == "centro" }
            val withOtherTank = profile.copy(vehicle = Vehicle(tankLiters = 30))

            vm.syncProfile(withOtherTank)
            val state = vm.uiState.first { it.filters.vehicle.tankLiters == 30 }

            assertEquals("centro", state.filters.search)
            assertEquals(1, vm.resets.value)
        }

    @Test
    fun `given an applied profile when another profile arrives then the exploration resets and the counter rises`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.syncProfile(profile)
            vm.onSearchChange("centro")
            vm.uiState.first { it.filters.search == "centro" }
            val other = initialProfile(Vehicle(), "p2")

            vm.syncProfile(other)
            val state = vm.uiState.first { it.filters.search.isEmpty() && it.filters.fuel == other.search.fuel }

            assertEquals(2, vm.resets.value)
            assertEquals(other.search.sortOrder, state.filters.sortOrder)
        }
}
