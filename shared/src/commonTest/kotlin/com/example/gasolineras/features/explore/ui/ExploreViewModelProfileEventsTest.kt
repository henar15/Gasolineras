package com.example.gasolineras.features.explore.ui

import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PROFILE_RETURN_THRESHOLD_MS
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.FakeRoutePlanner
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.keepHot
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** How Explore follows the active profile and the app lifecycle now that the ViewModel owns both. */
class ExploreViewModelProfileEventsTest {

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

    /** The state is computed on the test calculation dispatcher: let it run before reading. */
    private fun TestScope.state(vm: ExploreViewModel): ExploreUiState {
        advanceUntilIdle()
        return vm.uiState.value
    }

    @Test
    fun `given the screen is opened twice when the profile is followed then it is applied only once`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()

            // WHEN
            vm.onEvent(ExploreEvent.ScreenOpened)

            // THEN
            assertEquals(1, state(vm).resetCount)
        }

    @Test
    fun `given the app was away for a long time when it returns then Explore goes back to the profile`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.SearchChanged("centro"))
            vm.onEvent(ExploreEvent.AppStopped)
            clock.advance(PROFILE_RETURN_THRESHOLD_MS)

            // WHEN
            vm.onEvent(ExploreEvent.AppStarted)

            // THEN
            assertEquals(2, state(vm).resetCount)
            assertEquals("", state(vm).search)
        }

    @Test
    fun `given the app was away for a moment when it returns then the exploration is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.SearchChanged("centro"))
            vm.onEvent(ExploreEvent.AppStopped)
            clock.advance(PROFILE_RETURN_THRESHOLD_MS - 1)

            // WHEN
            vm.onEvent(ExploreEvent.AppStarted)

            // THEN
            assertEquals(1, state(vm).resetCount)
            assertEquals("centro", state(vm).search)
        }

    @Test
    fun `given changed filters when the bar saves them into the profile then it stores them and the exploration is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.FuelSelected(FuelType.DIESEL_A))
            vm.onEvent(ExploreEvent.SearchChanged("centro"))
            assertTrue(state(vm).profileModified)

            // WHEN
            vm.onEvent(ExploreEvent.SavedToProfile("home"))

            // THEN
            assertEquals(FuelType.DIESEL_A, profiles.profiles.value.active.search.fuel)
            assertEquals("centro", state(vm).search)
            assertEquals(1, state(vm).resetCount)
            assertFalse(state(vm).profileModified)
        }

    @Test
    fun `given changed filters when the bar saves them as a new profile then it becomes the active one and the exploration is kept`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.SortOrderSelected(SortOrder.PRICE))
            vm.onEvent(ExploreEvent.SearchChanged("centro"))

            // WHEN
            vm.onEvent(ExploreEvent.SavedAsNewProfile("Moto", VehicleType.MOTORCYCLE))

            // THEN
            val active = profiles.profiles.value.active
            assertEquals("Moto", active.name)
            assertEquals(VehicleType.MOTORCYCLE, active.type)
            assertEquals(SortOrder.PRICE, active.search.sortOrder)
            assertEquals("centro", state(vm).search)
            assertEquals(1, state(vm).resetCount)
        }

    @Test
    fun `given another profile when it is activated then Explore applies it`() = runTest(main.testDispatcher) {
        // GIVEN
        val other = profiles.create("Furgo", VehicleType.VAN, Vehicle(), SearchPreferences(FuelType.DIESEL_A))
        val vm = createViewModel()

        // WHEN
        vm.onEvent(ExploreEvent.ProfileActivated(other))

        // THEN
        assertEquals(FuelType.DIESEL_A, state(vm).filters.fuel)
        assertEquals(2, state(vm).resetCount)
    }

    @Test
    fun `given explored filters when the profile is restored then the filters go back to it`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val vm = createViewModel()
            vm.onEvent(ExploreEvent.FuelSelected(FuelType.DIESEL_A))

            // WHEN
            vm.onEvent(ExploreEvent.ProfileRestored)

            // THEN
            assertEquals(home.search.fuel, state(vm).filters.fuel)
            assertFalse(state(vm).profileModified)
        }
}
