package com.example.gasolineras.testing

import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import com.example.gasolineras.core.domain.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [UserPreferencesRepository]. */
class FakeUserPreferencesRepository(initial: UserPreferences = UserPreferences()) : UserPreferencesRepository {
    private val state = MutableStateFlow(initial)

    override val preferences: StateFlow<UserPreferences> = state.asStateFlow()

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }

    override suspend fun setHighContrast(enabled: Boolean) = state.update { it.copy(highContrast = enabled) }
}
