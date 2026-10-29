package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.LocationState
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.features.explore.domain.PlacePrompt
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.FakeRoutePlanner
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.SeededRepository
import com.example.gasolineras.testing.keepHot
import com.example.gasolineras.testing.testStation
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
import kotlin.test.assertNull

/** The place picker Explore offers when there is no location: a popup once, then a chip. */
class ExploreViewModelPlacePickerTest {

    private val main = MainDispatcherHelper()
    private val created = mutableListOf<ExploreViewModel>()
    private val noon = LocalDateTime(2026, 10, 19, 12, 0)
    private val toledoPlace = Place("Toledo", "Castilla-La Mancha", GeoCoordinate(39.8628, -4.0273))
    private val profiles = FakeProfilesRepository(Profiles(listOf(initialProfile(Vehicle(), "p0")), "p0"))

    private val stations: List<Station> = listOf(
        testStation(
            id = "T", brandLabel = "ROTULO T", brand = "OTRAS", schedule = "L-D: 24H",
            latitude = 39.8628, longitude = -4.0273, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.60)
        ),
        testStation(
            id = "M", brandLabel = "ROTULO M", brand = "OTRAS", schedule = "L-D: 24H",
            latitude = 40.4168, longitude = -3.7038, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.50)
        )
    )

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() {
        created.forEach { it.viewModelScope.cancel() }
        main.tearDown()
    }

    private fun TestScope.createViewModel(
        planner: FakeRoutePlanner = FakeRoutePlanner(places = listOf(toledoPlace))
    ): ExploreViewModel = ExploreViewModel(
        repository = SeededRepository(stations, parsing = StandardTestDispatcher(main.scheduler)).repository,
        planner = planner,
        profiles = profiles,
        refuels = FakeRefuelsRepository(),
        locationRepository = LocationRepositoryImpl(),
        exploration = ExplorationRepositoryImpl(),
        clock = FakeClock(noon.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()),
        calculation = StandardTestDispatcher(main.scheduler)
    ).also {
        created += it
        keepHot(it.uiState)
        it.onEvent(ExploreEvent.ScreenOpened)
    }

    /** The state is computed on the test calculation dispatcher: let it run before reading. */
    private fun TestScope.state(vm: ExploreViewModel): ExploreUiState {
        advanceUntilIdle()
        return vm.uiState.value
    }

    @Test
    fun `given the location is denied when the screen settles then the place picker opens`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()

            // WHEN
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.DIALOG, vm.uiState.first { !it.loading }.placePicker.prompt)
        }

    @Test
    fun `given the location is still being requested when the screen settles then no picker is offered`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()

            // WHEN
            vm.onEvent(ExploreEvent.LocationRequested)
            advanceUntilIdle()

            // THEN: read from a live emission (the state is kept hot), not from the initial value
            val requesting = state(vm)
            assertEquals(LocationState.Requesting, requesting.location)
            assertEquals(PlacePrompt.NONE, requesting.placePicker.prompt)
        }

    @Test
    fun `given the open picker when it is dismissed then the chip is offered`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))

            // WHEN
            vm.onEvent(ExploreEvent.PlacePickerDismissed)
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.CHIP, state(vm).placePicker.prompt)
        }

    @Test
    fun `given the chip when it is clicked then the picker opens again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlacePickerDismissed)

            // WHEN
            vm.onEvent(ExploreEvent.NoLocationChipClicked)
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.DIALOG, state(vm).placePicker.prompt)
        }

    @Test
    fun `given the picker when a place is typed then Photon places are offered and the list is not filtered by text`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))

            // WHEN
            vm.onEvent(ExploreEvent.PlaceQueryChanged("Toledo"))
            advanceUntilIdle()
            val state = vm.uiState.first { it.placePicker.places.isNotEmpty() }

            // THEN
            assertEquals(PlacePickerUiState(PlacePrompt.DIALOG, "Toledo", listOf(toledoPlace)), state.placePicker)
            assertEquals("", state.filters.search)
        }

    @Test
    fun `given the picker when a place is picked then it closes and the list is measured from the place`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlaceQueryChanged("Toledo"))

            // WHEN
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))
            advanceUntilIdle()
            val state = vm.uiState.first { it.hasSearchPosition && !it.loading && it.results.isNotEmpty() }

            // THEN
            assertEquals(PlacePickerUiState(PlacePrompt.NONE, query = ""), state.placePicker)
            assertEquals(toledoPlace.point, state.area)
            assertEquals(listOf("T"), state.results.map { it.station.id })
        }

    @Test
    fun `given the picker when a radius is selected then the radius filter changes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))

            // WHEN
            vm.onEvent(ExploreEvent.RadiusSelected(25))
            advanceUntilIdle()

            // THEN
            assertEquals(25, state(vm).filters.radiusKm)
        }

    @Test
    fun `given the picker was dismissed when the location is denied again then the chip stays`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlacePickerDismissed)

            // WHEN
            vm.onEvent(ExploreEvent.LocationRequested)
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            advanceUntilIdle()

            // THEN
            assertEquals(PlacePrompt.CHIP, state(vm).placePicker.prompt)
        }

    @Test
    fun `given a picked place when the location arrives later then the list stays on the place`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))

            // WHEN
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.Ok(40.4168, -3.7038)))
            advanceUntilIdle()
            val state = vm.uiState.first { it.location is LocationState.Available && !it.loading }

            // THEN
            assertEquals(toledoPlace.point, state.area)
            assertEquals(PlacePrompt.NONE, state.placePicker.prompt)
        }

    @Test
    fun `given the location is denied and a picked place when the profile is restored then the place is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.PermissionDenied))
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))
            vm.onEvent(ExploreEvent.RadiusSelected(25))

            // WHEN
            vm.onEvent(ExploreEvent.ProfileRestored)
            advanceUntilIdle()
            val restored = state(vm)

            // THEN
            assertEquals(toledoPlace.point, restored.area)
            assertEquals(PlacePrompt.NONE, restored.placePicker.prompt)
            assertEquals(false, restored.profileModified)
        }

    @Test
    fun `given the user location and a picked place when the profile is restored then the place is cleared`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.LocationResultReceived(LocationResult.Ok(40.4168, -3.7038)))
            vm.onEvent(ExploreEvent.PlaceSuggestionPicked(toledoPlace))

            // WHEN
            vm.onEvent(ExploreEvent.ProfileRestored)
            advanceUntilIdle()

            // THEN
            assertNull(state(vm).area)
        }
}
