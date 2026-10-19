package com.example.gasolineras.features.settings.ui

import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import com.example.gasolineras.testing.FakeUserPreferencesRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsViewModelTest {

    private val main = MainDispatcherHelper()
    private lateinit var repository: FakeUserPreferencesRepository

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private fun createViewModel(initial: UserPreferences = UserPreferences()): SettingsViewModel {
        repository = FakeUserPreferencesRepository(initial)
        return SettingsViewModel(repository)
    }

    @Test
    fun `given stored preferences when the view model is created then the state shows them from the start`() =
        runTest(main.testDispatcher) {
            val viewModel = createViewModel(UserPreferences(themeMode = ThemeMode.DARK, highContrast = true))

            assertEquals(SettingsUiState(themeMode = ThemeMode.DARK, highContrast = true), viewModel.uiState.value)
        }

    @Test
    fun `given the light theme is chosen when the event arrives then it is stored and shown`() =
        runTest(main.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onEvent(SettingsEvent.ThemeModeChosen(ThemeMode.LIGHT))

            assertEquals(ThemeMode.LIGHT, repository.preferences.value.themeMode)
            assertEquals(ThemeMode.LIGHT, viewModel.uiState.first { it.themeMode == ThemeMode.LIGHT }.themeMode)
        }

    @Test
    fun `given high contrast is switched on when the event arrives then it is stored and shown`() =
        runTest(main.testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onEvent(SettingsEvent.HighContrastChanged(true))

            assertEquals(true, repository.preferences.value.highContrast)
            assertEquals(true, viewModel.uiState.first { it.highContrast }.highContrast)
        }

    @Test
    fun `given another change in the repository when it arrives then the state follows it`() =
        runTest(main.testDispatcher) {
            val viewModel = createViewModel()

            repository.setThemeMode(ThemeMode.DARK)

            assertEquals(ThemeMode.DARK, viewModel.uiState.first { it.themeMode == ThemeMode.DARK }.themeMode)
        }
}
