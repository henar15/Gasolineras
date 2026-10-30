package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.SavedStateHandle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileEditorViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private fun profile(id: String, name: String = "Car $id") = VehicleProfile(
        id = id, name = name, type = VehicleType.CAR, vehicle = Vehicle(), search = SearchPreferences(FuelType.DIESEL_A)
    )

    private val profiles = FakeProfilesRepository(Profiles(listOf(profile("a"), profile("b")), activeId = "a"))

    /**
     * The state is only kept fresh while someone collects it, so the test collects it in the background. The screen
     * sends [ProfileEditorEvent.ScreenOpened] as soon as it appears, so by default the test does too.
     */
    private fun TestScope.createViewModel(
        profileId: String? = "a",
        repository: ProfilesRepository = profiles,
        open: Boolean = true,
        savedState: SavedStateHandle = SavedStateHandle()
    ) = ProfileEditorViewModel(repository, profileId, savedState).also { viewModel ->
        backgroundScope.launch { viewModel.uiState.collect {} }
        if (open) viewModel.onEvent(ProfileEditorEvent.ScreenOpened)
    }

    private fun ProfileEditorViewModel.state() = uiState.value

    @Test
    fun `given an existing profile when the editor opens then its data is shown without changes`() =
        runTest(main.testDispatcher) {
            // WHEN
            val state = createViewModel("a").state()

            // THEN
            assertEquals(profile("a"), state.draft)
            assertFalse(state.isNew)
            assertFalse(state.hasChanges)
            assertTrue(state.canDelete)
        }

    @Test
    fun `given no profile id when the editor opens then it is a new car with an empty name that cannot be deleted`() =
        runTest(main.testDispatcher) {
            // WHEN
            val state = createViewModel(profileId = null).state()

            // THEN
            assertTrue(state.isNew)
            assertEquals("", state.draft.name)
            assertFalse(state.validName)
            assertFalse(state.canDelete)
        }

    @Test
    fun `given the only profile when the editor opens then it cannot be deleted`() = runTest(main.testDispatcher) {
        // GIVEN
        val single = FakeProfilesRepository(Profiles(listOf(profile("a")), activeId = "a"))

        // WHEN
        val state = createViewModel("a", repository = single).state()

        // THEN
        assertFalse(state.canDelete)
    }

    @Test
    fun `given an unknown profile id when the editor opens then it finishes at once`() = runTest(main.testDispatcher) {
        // WHEN
        val state = createViewModel("missing").state()

        // THEN
        assertTrue(state.finished)
    }

    @Test
    fun `given a long name when it is typed then it is cut to the maximum length`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel("a")

        // WHEN
        viewModel.onEvent(ProfileEditorEvent.NameChanged("x".repeat(MAX_PROFILE_NAME_LENGTH + 10)))

        // THEN
        assertEquals(MAX_PROFILE_NAME_LENGTH, viewModel.uiState.first { it.hasChanges }.draft.name.length)
    }

    @Test
    fun `given the fields are edited when the events arrive then the draft follows`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel("a")

        // WHEN
        viewModel.onEvent(ProfileEditorEvent.TypeSelected(VehicleType.VAN))
        viewModel.onEvent(ProfileEditorEvent.FuelSelected(FuelType.GASOLINE_98_E5))
        viewModel.onEvent(ProfileEditorEvent.SortOrderSelected(SortOrder.PRICE))
        viewModel.onEvent(ProfileEditorEvent.RadiusSelected(null))
        viewModel.onEvent(ProfileEditorEvent.VehicleChanged(Vehicle(tankLiters = 70)))

        // THEN
        val draft = viewModel.uiState.first { it.draft.vehicle.tankLiters == 70 }.draft
        assertEquals(VehicleType.VAN, draft.type)
        assertEquals(SearchPreferences(FuelType.GASOLINE_98_E5, SortOrder.PRICE, radiusKm = null), draft.search)
    }

    @Test
    fun `given a gasoline car when the bifuel is switched on then the usual fuel becomes LPG`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a")
            val vehicle = viewModel.uiState.first { !it.loading }.draft.vehicle

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.VehicleChanged(vehicle.withBifuel(true)))

            // THEN
            val draft = viewModel.uiState.first { it.draft.vehicle.bifuelLpg }.draft
            assertEquals(FuelType.LPG, draft.search.fuel)
        }

    @Test
    fun `given a blank name when saving then nothing is saved and the editor stays open`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel(profileId = null)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)

            // THEN
            assertFalse(viewModel.state().finished)
            assertEquals(2, profiles.current.items.size)
        }

    @Test
    fun `given a profile with no name of its own when saving then it keeps the default name and the editor finishes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val repository = FakeProfilesRepository(Profiles(listOf(profile("a", name = "")), activeId = "a"))
            val viewModel = createViewModel("a", repository)
            viewModel.onEvent(ProfileEditorEvent.VehicleChanged(Vehicle(tankLiters = 40)))

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)

            // THEN
            assertTrue(viewModel.state().validName)
            assertEquals("", repository.current.items.single().name)
            assertTrue(viewModel.uiState.first { it.finished }.finished)
        }

    @Test
    fun `given an edited profile when saving then it is refreshed with the trimmed name and the editor finishes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("b")
            viewModel.onEvent(ProfileEditorEvent.NameChanged("  Furgo  "))

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)

            // THEN
            assertEquals("Furgo", profiles.current.items.first { it.id == "b" }.name)
            assertTrue(viewModel.uiState.first { it.finished }.finished)
        }

    @Test
    fun `given a new car when saving then it is created and made the active one`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel(profileId = null)
        viewModel.onEvent(ProfileEditorEvent.NameChanged("Moto"))
        viewModel.onEvent(ProfileEditorEvent.TypeSelected(VehicleType.MOTORCYCLE))

        // WHEN
        viewModel.onEvent(ProfileEditorEvent.SaveClicked)

        // THEN
        val current = profiles.current
        assertEquals(3, current.items.size)
        assertEquals("Moto", current.active.name)
        assertEquals(VehicleType.MOTORCYCLE, current.active.type)
        assertTrue(viewModel.uiState.first { it.finished }.finished)
    }

    @Test
    fun `given a double tap on save when the second event arrives then only one car is created`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel(profileId = null)
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Moto"))

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)

            // THEN
            assertEquals(3, profiles.current.items.size)
        }

    @Test
    fun `given no changes when going back then the editor finishes`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel("a")

        // WHEN
        viewModel.onEvent(ProfileEditorEvent.BackClicked)

        // THEN
        assertTrue(viewModel.uiState.first { it.finished }.finished)
    }

    @Test
    fun `given pending changes when going back then confirmation is requested instead of leaving`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a")
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Other"))

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.BackClicked)

            // THEN
            val state = viewModel.uiState.first { it.confirmDiscard }
            assertFalse(state.finished)
        }

    @Test
    fun `given the discard confirmation when it is confirmed then the editor finishes without saving`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a")
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Other"))
            viewModel.onEvent(ProfileEditorEvent.BackClicked)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.DiscardConfirmed)

            // THEN
            assertTrue(viewModel.uiState.first { it.finished }.finished)
            assertEquals("Car a", profiles.current.items.first().name)
        }

    @Test
    fun `given the discard confirmation when it is dismissed then the editing continues`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a")
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Other"))
            viewModel.onEvent(ProfileEditorEvent.BackClicked)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.DiscardDismissed)

            // THEN
            val state = viewModel.state()
            assertFalse(state.confirmDiscard)
            assertFalse(state.finished)
        }

    @Test
    fun `given a deletable profile when the deletion is confirmed then it is removed and the editor finishes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("b")
            viewModel.onEvent(ProfileEditorEvent.DeleteClicked)
            assertTrue(viewModel.uiState.first { it.confirmDelete }.confirmDelete)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.DeleteConfirmed)

            // THEN
            assertEquals(listOf("a"), profiles.current.items.map { it.id })
            assertTrue(viewModel.uiState.first { it.finished }.finished)
        }

    @Test
    fun `given the deletion dialog when it is dismissed then nothing is deleted`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel("b")
        viewModel.onEvent(ProfileEditorEvent.DeleteClicked)

        // WHEN
        viewModel.onEvent(ProfileEditorEvent.DeleteDismissed)

        // THEN
        assertFalse(viewModel.state().confirmDelete)
        assertEquals(2, profiles.current.items.size)
    }

    @Test
    fun `given the only profile when the deletion is requested then the dialog does not open`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val single = FakeProfilesRepository(Profiles(listOf(profile("a")), activeId = "a"))
            val viewModel = createViewModel("a", repository = single)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.DeleteClicked)

            // THEN
            assertFalse(viewModel.state().confirmDelete)
        }

    @Test
    fun `given the screen has not opened yet when events arrive then the editor is loading and ignores them`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a", open = false)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Otro"))
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)

            // THEN
            assertTrue(viewModel.state().loading)
            assertEquals(profiles.current.items.map { it.name }, listOf("Car a", "Car b"))
        }

    @Test
    fun `given the screen opens when the car is read then loading ends and the draft is the stored car`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a", open = false)

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.ScreenOpened)

            // THEN
            val state = viewModel.uiState.first { !it.loading }
            assertEquals(profile("a"), state.draft)
        }

    @Test
    fun `given a failing database when saving then the error is shown and the editor stays open and usable`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("a")
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Nuevo nombre"))
            profiles.failure = AppError.StorageFailure()

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)

            // THEN
            val state = viewModel.uiState.first { it.error != null }
            assertIs<AppError.StorageFailure>(state.error)
            assertFalse(state.finished)
            assertFalse(state.saving)
            assertEquals("Nuevo nombre", state.draft.name)
            assertEquals("Car a", profiles.current.items.first().name)
        }

    @Test
    fun `given a failing database when the deletion is confirmed then the error is shown and the car stays`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel("b")
            viewModel.onEvent(ProfileEditorEvent.DeleteClicked)
            viewModel.uiState.first { it.confirmDelete }
            profiles.failure = AppError.StorageFailure()

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.DeleteConfirmed)

            // THEN
            val state = viewModel.uiState.first { it.error != null }
            assertIs<AppError.StorageFailure>(state.error)
            assertFalse(state.finished)
            assertEquals(2, profiles.current.items.size)
        }

    @Test
    fun `given an error was shown when it is dismissed then the state forgets it`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel("a")
        viewModel.onEvent(ProfileEditorEvent.NameChanged("X"))
        profiles.failure = AppError.StorageFailure()
        viewModel.onEvent(ProfileEditorEvent.SaveClicked)
        viewModel.uiState.first { it.error != null }

        // WHEN
        viewModel.onEvent(ProfileEditorEvent.ErrorDismissed)

        // THEN
        assertNull(viewModel.uiState.first { it.error == null }.error)
    }

    // ------------------------------------------------- the draft survives the process being killed

    @Test
    fun `given an edited draft when the process is killed and the editor reopens then the draft is restored`() =
        runTest(main.testDispatcher) {
            // GIVEN: the user edits car "a"; the system kills the process, so the ViewModel is lost but the saved state
            // of the entry comes back
            val savedState = SavedStateHandle()
            val before = createViewModel("a", savedState = savedState)
            before.onEvent(ProfileEditorEvent.NameChanged("Furgo"))
            before.onEvent(ProfileEditorEvent.TypeSelected(VehicleType.VAN))

            // WHEN
            val after = createViewModel("a", savedState = SavedStateHandle(savedState.keys().associateWith { savedState.get<Any>(it) }))

            // THEN: the draft is back and it still counts as an unsaved change
            val state = after.state()
            assertEquals("Furgo", state.draft.name)
            assertEquals(VehicleType.VAN, state.draft.type)
            assertTrue(state.hasChanges)
            assertEquals("Car a", state.savedName)
        }

    @Test
    fun `given an edited new car when the process is killed and the editor reopens then the draft is restored`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val savedState = SavedStateHandle()
            createViewModel(profileId = null, savedState = savedState).onEvent(ProfileEditorEvent.NameChanged("Moto"))

            // WHEN
            val after = createViewModel(
                profileId = null,
                savedState = SavedStateHandle(savedState.keys().associateWith { savedState.get<Any>(it) })
            )

            // THEN
            assertEquals("Moto", after.state().draft.name)
            assertTrue(after.state().isNew)
        }

    @Test
    fun `given a saved draft when the editor finishes then the draft is forgotten`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val savedState = SavedStateHandle()
            val viewModel = createViewModel("a", savedState = savedState)
            viewModel.onEvent(ProfileEditorEvent.NameChanged("Furgo"))
            assertTrue(savedState.contains("profile_editor_draft"))

            // WHEN
            viewModel.onEvent(ProfileEditorEvent.SaveClicked)
            viewModel.uiState.first { it.finished }

            // THEN
            assertFalse(savedState.contains("profile_editor_draft"))
        }

    @Test
    fun `given an unreadable saved draft when the editor opens then it starts from the stored car`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val savedState = SavedStateHandle(mapOf("profile_editor_draft" to "{not json"))

            // WHEN
            val state = createViewModel("a", savedState = savedState).state()

            // THEN
            assertEquals(profile("a"), state.draft)
            assertFalse(state.hasChanges)
        }
}
