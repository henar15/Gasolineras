package com.example.gasolineras.features.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import com.example.gasolineras.core.domain.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the user changes in the settings. */
sealed interface SettingsEvent {
    data class ThemeModeChosen(val mode: ThemeMode) : SettingsEvent
    data class HighContrastChanged(val enabled: Boolean) : SettingsEvent
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false
)

class SettingsViewModel(private val repository: UserPreferencesRepository) : ViewModel() {

    /** Its first value is already the stored one (the repository reads it before the first frame). */
    val uiState: StateFlow<SettingsUiState> = repository.preferences
        .map { it.toUiState() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            repository.preferences.value.toUiState()
        )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.ThemeModeChosen -> viewModelScope.launch { repository.setThemeMode(event.mode) }
            is SettingsEvent.HighContrastChanged -> viewModelScope.launch { repository.setHighContrast(event.enabled) }
        }
    }

    private fun UserPreferences.toUiState() = SettingsUiState(themeMode, highContrast)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
