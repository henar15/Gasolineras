package com.example.gasolineras.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A DataStore whose stored value is only delivered once the test opens [gate]; nothing is ever written. */
private class GatedDataStore(private val gate: CompletableDeferred<Unit>) : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow {
        gate.await()
        emit(preferencesOf(stringPreferencesKey("theme_mode") to ThemeMode.DARK.name))
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        error("Not used by these tests")
}

class UserPreferencesStartupReadTest {

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `given a startup read that does not block when created then the first value is the default and the stored one arrives afterwards`() =
        runTest {
            // GIVEN a stored value that is not available yet and a startup read that cannot block (web)
            val gate = CompletableDeferred<Unit>()
            val repository = UserPreferencesRepositoryImpl(
                dataStore = GatedDataStore(gate),
                scope = backgroundScope,
                startupRead = { default, _ -> default }
            )
            runCurrent()

            // WHEN it is created THEN the first value is the default
            assertEquals(UserPreferences(), repository.preferences.value)

            // WHEN the stored value arrives THEN it replaces the default
            gate.complete(Unit)
            runCurrent()
            assertEquals(UserPreferences(themeMode = ThemeMode.DARK), repository.preferences.value)
        }
}
