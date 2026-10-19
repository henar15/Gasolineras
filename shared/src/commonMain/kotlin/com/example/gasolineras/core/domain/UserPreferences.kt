package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Higher-contrast scheme and opaque surfaces instead of "glass". */
    val highContrast: Boolean = false
)

/** The user's settings. */
interface UserPreferencesRepository {
    /** Hot state whose first value is already the stored one, so the first frame comes out with the right theme. */
    val preferences: StateFlow<UserPreferences>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setHighContrast(enabled: Boolean)
}
