package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PROFILE_RETURN_THRESHOLD_MS
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.features.explore.domain.StationSelection
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.FakeRoutePlanner
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.keepHot
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The selected station lives in the ViewModel, so every layout (phone sheet, two panes) and every recreation (rotation)
 * sees the same one (R1b).
 */
class ExploreViewModelSelectionTest {

    private val main = MainDispatcherHelper()
    private val created = mutableListOf<ExploreViewModel>()
    private val clock = FakeClock(nowMs = 1_000_000L)
    private val home = initialProfile(Vehicle(), "home")
    private val profiles = FakeProfilesRepository(Profiles(listOf(home), activeId = "home"))

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() {
        created.forEach { it.viewModelScope.cancel() }
        main.tearDown()
    }

    private fun TestScope.createViewModel(): ExploreViewModel = ExploreViewModel(
        repository = FakeStationRepository(),
        planner = FakeRoutePlanner(),
        profiles = profiles,
        refuels = FakeRefuelsRepository(),
        locationRepository = LocationRepositoryImpl(),
        exploration = ExplorationRepositoryImpl(),
        clock = clock,
        calculation = StandardTestDispatcher(main.scheduler)
    ).also {
        created += it
        keepHot(it.uiState)
        it.onEvent(ExploreEvent.ScreenOpened)
    }

    private fun TestScope.state(vm: ExploreViewModel): ExploreUiState {
        advanceUntilIdle()
        return vm.uiState.value
    }

    @Test
    fun `given nothing selected when the screen opens then there is no selection`() = runTest(main.testDispatcher) {
        // WHEN
        val vm = createViewModel()

        // THEN
        assertEquals(StationSelection(), state(vm).selection)
    }

    @Test
    fun `given nothing selected when a pin is selected then the station is marked without a detail`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()

            // WHEN
            vm.onEvent(ExploreEvent.StationSelected("a"))

            // THEN
            assertEquals(StationSelection(id = "a", detailOpen = false), state(vm).selection)
        }

    @Test
    fun `given a marked station when its detail is opened then the detail is open`() = runTest(main.testDispatcher) {
        // GIVEN
        val vm = createViewModel()
        vm.onEvent(ExploreEvent.StationSelected("a"))

        // WHEN
        vm.onEvent(ExploreEvent.DetailOpened("a"))

        // THEN
        assertEquals(StationSelection(id = "a", detailOpen = true), state(vm).selection)
    }

    @Test
    fun `given an open detail when it is closed then the station stays marked`() = runTest(main.testDispatcher) {
        // GIVEN
        val vm = createViewModel()
        vm.onEvent(ExploreEvent.DetailOpened("a"))

        // WHEN
        vm.onEvent(ExploreEvent.DetailClosed)

        // THEN
        assertEquals(StationSelection(id = "a", detailOpen = false), state(vm).selection)
    }

    @Test
    fun `given an open detail when the selection is cleared then nothing is selected`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("a"))

            // WHEN
            vm.onEvent(ExploreEvent.SelectionCleared)

            // THEN
            assertEquals(StationSelection(), state(vm).selection)
        }

    @Test
    fun `given a selected station when the filters change then the selection is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("a"))

            // WHEN
            vm.onEvent(ExploreEvent.FuelSelected(FuelType.DIESEL_A))

            // THEN
            assertEquals(StationSelection(id = "a", detailOpen = true), state(vm).selection)
        }

    @Test
    fun `given a selected station when the screen is read again by another layout then it sees the same selection`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("a"))
            advanceUntilIdle()

            // WHEN
            val seenByTheOtherLayout = vm.uiState.first().selection

            // THEN
            assertEquals(StationSelection(id = "a", detailOpen = true), seenByTheOtherLayout)
        }

    @Test
    fun `given a selected station when a profile is applied then the selection closes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.DetailOpened("a"))

            // WHEN
            vm.onEvent(ExploreEvent.ProfileRestored)

            // THEN
            assertEquals(StationSelection(), state(vm).selection)
        }

    @Test
    fun `given a selected station when the app returns after a long absence then the selection closes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.StationSelected("a"))
            vm.onEvent(ExploreEvent.AppStopped)
            clock.advance(PROFILE_RETURN_THRESHOLD_MS)

            // WHEN
            vm.onEvent(ExploreEvent.AppStarted)

            // THEN
            assertEquals(StationSelection(), state(vm).selection)
        }

    @Test
    fun `given a selected station when the app returns after a moment then the selection is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.StationSelected("a"))
            vm.onEvent(ExploreEvent.AppStopped)
            clock.advance(PROFILE_RETURN_THRESHOLD_MS - 1)

            // WHEN
            vm.onEvent(ExploreEvent.AppStarted)

            // THEN
            assertEquals(StationSelection(id = "a", detailOpen = false), state(vm).selection)
        }
}
