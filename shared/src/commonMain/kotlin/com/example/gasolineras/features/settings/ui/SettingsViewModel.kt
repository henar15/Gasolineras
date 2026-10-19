package com.example.gasolineras.features.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.settings.AppSettings
import com.example.gasolineras.core.settings.SettingsRepository
import com.example.gasolineras.core.settings.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    // Read synchronously at startup: it is a two-line file and that way the first frame already comes out with the
    // right theme (no light → dark flicker).
    private val _settings = MutableStateFlow(repository.read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun onThemeModeChange(mode: ThemeMode) = change { it.copy(themeMode = mode) }

    fun onHighContrastChange(active: Boolean) = change { it.copy(highContrast = active) }

    private fun change(change: (AppSettings) -> AppSettings) {
        _settings.update(change)
        val value = _settings.value
        viewModelScope.launch(Dispatchers.Default) { repository.save(value) }
    }
}
