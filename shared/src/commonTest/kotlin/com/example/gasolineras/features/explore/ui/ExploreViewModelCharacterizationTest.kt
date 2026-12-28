package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LoadEvent
import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.StationRepository
import kotlinx.coroutines.flow.Flow
import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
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
    private val created = mutableListOf<ExploreViewModel>()

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() {
        // Nothing clears a ViewModel in a test: cancel its scope so it cannot keep running after the test.
        created.forEach { it.viewModelScope.cancel() }
        main.tearDown()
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

    private val profileRepository = FakeProfilesRepository(Profiles(listOf(initialProfile(Vehicle(), "p0")), "p0"))

    private fun TestScope.viewModel(data: List<Station> = stations): ExploreViewModel {
        val repo = SeededRepository(data, parsing = StandardTestDispatcher(main.scheduler))
        return ExploreViewModel(
            repository = repo.repository,
            planner = FakeRoutePlanner(),
            profiles = profileRepository,
            refuels = FakeRefuelsRepository(),
            locationRepository = LocationRepositoryImpl(),
            exploration = ExplorationRepositoryImpl(),
            calculation = StandardTestDispatcher(main.scheduler),
            clock = FakeClock(noon.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds())
        ).also {
            created += it
            it.onEvent(ExploreEvent.ScreenOpened)
        }
    }

    private suspend fun ExploreViewModel.settled(
        condition: (ExploreUiState) -> Boolean = { true }
    ): ExploreUiState = uiState.first { !it.loading && !it.updating && it.date.isNotEmpty() && condition(it) }

    private fun ExploreUiState.ids(): List<String> = results.map { it.station.id }

    @Test
    fun `given the location is denied when a place is picked then the list is measured and sorted from the place`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = viewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.DISTANCE))

            // WHEN
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(Place("Madrid", "Madrid", GeoCoordinate(40.4168, -3.7038))))
            advanceUntilIdle()
            val state = vm.settled { it.hasSearchPosition && it.results.isNotEmpty() }

            // THEN
            assertEquals(LocationState.Denied, state.location)
            assertEquals(SortOrder.DISTANCE, state.shownSortOrder)
            assertEquals(listOf("A", "F", "B", "C"), state.ids())
        }

    @Test
    fun `given the location is denied when nothing is picked then price is shown and the profile order is untouched`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = viewModel()

            // WHEN
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            // THEN
            assertEquals(false, state.hasSearchPosition)
            assertEquals(SortOrder.PRICE, state.shownSortOrder)
            assertEquals(SortOrder.BEST, state.filters.sortOrder)
            assertEquals(false, state.profileModified)
        }

    @Test
    fun `given a fresh cache when the location arrives then it lists the stations inside the default radius`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()

            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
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

            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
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
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.PRICE))

            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(listOf("C", "B", "F", "A"), state.ids())
        }

    @Test
    fun `given the distance order when listing then stations are sorted by distance ascending`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.DISTANCE))

            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(listOf("A", "F", "B", "C"), state.ids())
            assertNotNull(state.results.first().distanceKm)
        }

    @Test
    fun `given no radius limit when listing then far stations are included`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onEvent(ExploreEvent.RadiusSelected(null))

        vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
        advanceUntilIdle()
        val state = vm.settled { it.results.isNotEmpty() }

        assertEquals(setOf("A", "B", "C", "D", "F"), state.ids().toSet())
    }

    @Test
    fun `given another fuel when listing then only stations selling it appear`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onEvent(ExploreEvent.FuelSelected(FuelType.DIESEL_A))

        vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
        advanceUntilIdle()
        val state = vm.settled { it.results.isNotEmpty() }

        assertEquals(listOf("E"), state.ids())
        assertEquals(1.60, state.results.single().price)
    }

    @Test
    fun `given a maximum price when listing then dearer stations are dropped and the filter counts as active`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onEvent(ExploreEvent.MaxPriceChanged(1.72))

            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(setOf("B", "C"), state.ids().toSet())
            assertEquals(1, state.activeFilters)
        }

    @Test
    fun `given a brand filter when listing then only that brand appears`() = runTest(main.testDispatcher) {
        val vm = viewModel()
        vm.onEvent(ExploreEvent.BrandToggled("REPSOL"))

        vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
        advanceUntilIdle()
        val state = vm.settled { it.results.isNotEmpty() }

        assertEquals(listOf("F"), state.ids())
        assertTrue("REPSOL" in state.availableBrands)
    }

    @Test
    fun `given a text search when the debounce passes then the radius is ignored and the whole country is searched`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
            advanceUntilIdle()
            vm.settled { it.results.isNotEmpty() }

            vm.onEvent(ExploreEvent.SearchChanged("rotulo d"))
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
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.DISTANCE))

            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()
            val state = vm.settled { it.results.isNotEmpty() }

            assertEquals(LocationState.Denied, state.location)
            assertEquals(AreaDescription.WholeCountry, state.scope)
            assertEquals(listOf("D", "C", "B", "F", "A"), state.ids())
            assertTrue(state.results.all { it.distanceKm == null })
        }

    @Test
    fun `given a maximum price when selecting a fuel whose scale does not reach it then the maximum price is cleared`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = viewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.MaxPriceChanged(1.2))

            // WHEN
            vm.onEvent(ExploreEvent.FuelSelected(FuelType.HYDROGEN))
            advanceUntilIdle()

            // THEN
            assertNull(vm.settled().filters.maxPrice)
        }

    @Test
    fun `given active filters when clearing them then fuel and order stay and the rest resets`() =
        runTest(main.testDispatcher) {
            val vm = viewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.FuelSelected(FuelType.GASOLINE_95_E10))
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.PRICE))
            vm.onEvent(ExploreEvent.MaxPriceChanged(1.0))
            vm.onEvent(ExploreEvent.Only24hChanged(true))
            vm.onEvent(ExploreEvent.BrandToggled("REPSOL"))
            vm.onEvent(ExploreEvent.SearchChanged("algo"))

            vm.onEvent(ExploreEvent.FiltersCleared)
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

    private val profile = initialProfile(Vehicle(), "p1").let {
        it.copy(search = SearchPreferences(FuelType.DIESEL_A, SortOrder.PRICE, radiusKm = 25, brands = setOf("REPSOL")))
    }

    @Test
    fun `given the first profile sync when applying it then filters come from the profile and the reset counter rises`() =
        runTest(main.testDispatcher) {
            profileRepository.createAndActivate("P1", VehicleType.CAR, profile.vehicle, profile.search)
            val vm = viewModel()

            val state = vm.uiState.first { it.filters.fuel == FuelType.DIESEL_A }

            assertEquals(SortOrder.PRICE, state.filters.sortOrder)
            assertEquals(25, state.filters.radiusKm)
            assertEquals(setOf("REPSOL"), state.filters.brands)
            assertEquals(1, state.resetCount)
        }

    @Test
    fun `given an applied profile when only its vehicle changes then the exploration is kept`() =
        runTest(main.testDispatcher) {
            val activeId = profileRepository.createAndActivate("P1", VehicleType.CAR, profile.vehicle, profile.search)
            val vm = viewModel()
            vm.onEvent(ExploreEvent.SearchChanged("centro"))
            vm.uiState.first { it.filters.search == "centro" }
            val applied = profileRepository.current.active

            profileRepository.refresh(applied.copy(vehicle = Vehicle(tankLiters = 30)))
            val state = vm.uiState.first { it.filters.vehicle.tankLiters == 30 }

            assertEquals(activeId, applied.id)
            assertEquals("centro", state.filters.search)
            assertEquals(1, state.resetCount)
        }

    @Test
    fun `given an applied profile when another profile arrives then the exploration resets and the counter rises`() =
        runTest(main.testDispatcher) {
            profileRepository.createAndActivate("P1", VehicleType.CAR, profile.vehicle, profile.search)
            val vm = viewModel()
            vm.onEvent(ExploreEvent.SearchChanged("centro"))
            vm.uiState.first { it.filters.search == "centro" }

            val other = SearchPreferences(FuelType.GASOLINE_95_E10, SortOrder.DISTANCE)
            profileRepository.createAndActivate("P2", VehicleType.CAR, Vehicle(), other)
            val state = vm.uiState.first { it.filters.search.isEmpty() && it.filters.fuel == other.fuel }

            assertEquals(2, state.resetCount)
            assertEquals(other.sortOrder, state.filters.sortOrder)
        }

    @Test
    fun `given a forced reload when the radius changes afterwards then only the reload forces the network`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val seeded = SeededRepository(stations, parsing = StandardTestDispatcher(main.scheduler))
            val forceFlags = mutableListOf<Boolean>()
            val recording = object : StationRepository {
                override fun knownStation(id: String) = seeded.repository.knownStation(id)
                override suspend fun load(loadArea: LoadArea, forceNetwork: Boolean): StationListing =
                    seeded.repository.load(loadArea, forceNetwork)

                override fun stations(loadArea: LoadArea, forceNetwork: Boolean): Flow<LoadEvent> {
                    forceFlags += forceNetwork
                    return seeded.repository.stations(loadArea, forceNetwork)
                }
            }
            val vm = ExploreViewModel(
                repository = recording,
                planner = FakeRoutePlanner(),
                profiles = profileRepository,
                refuels = FakeRefuelsRepository(),
                locationRepository = LocationRepositoryImpl(),
                exploration = ExplorationRepositoryImpl(),
                calculation = StandardTestDispatcher(main.scheduler),
                clock = FakeClock(noon.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds())
            ).also {
                created += it
                it.onEvent(ExploreEvent.ScreenOpened)
            }
            vm.onEvent(ExploreEvent.LocationResultReceived(madrid))
            advanceUntilIdle()
            forceFlags.clear()

            // WHEN
            vm.onEvent(ExploreEvent.ReloadRequested(force = true))
            advanceUntilIdle()
            vm.onEvent(ExploreEvent.RadiusSelected(null))
            advanceUntilIdle()

            // THEN
            assertEquals(listOf(true, false), forceFlags)
        }
}
