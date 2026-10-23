package com.example.gasolineras.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import com.example.gasolineras.core.domain.UserPreferencesRepository
import com.example.gasolineras.core.utils.runBlockingAtStartup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.io.IOException

private val THEME_MODE = stringPreferencesKey("theme_mode")
private val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")

/**
 * DataStore-backed settings. The stored value is read once when it is created, blocking where the platform allows it
 * (Android, iOS: before the first frame). [startupRead] decides how: it gets the defaults and the real read, and
 * returns the first value; where it cannot block (web) it returns the defaults and the stored value arrives later.
 */
class UserPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    scope: CoroutineScope,
    startupRead: (default: UserPreferences, read: suspend () -> UserPreferences) -> UserPreferences =
        { default, read -> runBlockingAtStartup(default, read) }
) : UserPreferencesRepository {

    private val stored: Flow<UserPreferences> = dataStore.data
        .catch { e ->
            // An unreadable file must not crash the app: the defaults apply until it can be read again.
            if (e !is IOException) throw e
            Logger.withTag("Preferences").e(e) { "Preferences file unreadable, using the defaults" }
            emit(emptyPreferences())
        }
        .map { it.toUserPreferences() }

    override val preferences: StateFlow<UserPreferences> =
        stored.stateIn(scope, SharingStarted.Eagerly, startupRead(UserPreferences()) { stored.first() })

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setHighContrast(enabled: Boolean) {
        dataStore.edit { it[HIGH_CONTRAST] = enabled }
    }

    private fun Preferences.toUserPreferences() = UserPreferences(
        themeMode = ThemeMode.entries.firstOrNull { it.name == this[THEME_MODE] } ?: ThemeMode.SYSTEM,
        highContrast = this[HIGH_CONTRAST] ?: false
    )
}
