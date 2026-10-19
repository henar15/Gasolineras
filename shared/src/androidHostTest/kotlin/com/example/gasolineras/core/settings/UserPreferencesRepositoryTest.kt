package com.example.gasolineras.core.settings

import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.domain.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.writeString
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class UserPreferencesRepositoryTest {

    private val dir = Path(SystemTemporaryDirectory, "prefs-test-${Random.nextLong()}").also {
        SystemFileSystem.createDirectories(it)
    }

    @AfterTest
    fun cleanUp() {
        SystemFileSystem.list(dir).forEach { SystemFileSystem.delete(it) }
        SystemFileSystem.delete(dir)
    }

    // DataStore allows one active instance per file: each "process" gets its own scope that the test closes. It runs on
    // a real dispatcher: the repository blocks the calling thread for its first read, which a virtual one cannot serve.
    private fun open(): Pair<UserPreferencesRepositoryImpl, CoroutineScope> {
        val scope = CoroutineScope(Dispatchers.Default + Job())
        val storage = preferencesStorage(FileSystem.SYSTEM, dir.toString())
        val store = createPreferencesDataStore(storage, scope.coroutineContext)
        return UserPreferencesRepositoryImpl(store, scope) to scope
    }

    // Real time: runTest's virtual clock would expire the timeout while DataStore works on a real thread.
    private suspend fun <T> awaitReal(block: suspend () -> T): T =
        withContext(Dispatchers.Default) { withTimeout(5_000) { block() } }

    @Test
    fun `given no file when opening the repository then the defaults are the first value`() = runTest {
        val (repository, scope) = open()

        assertEquals(UserPreferences(), repository.preferences.value)
        scope.cancel()
    }

    @Test
    fun `given a saved theme when the repository is opened again then it is the first value`() = runTest {
        val (first, firstScope) = open()
        first.setThemeMode(ThemeMode.DARK)
        // Wait for the state to catch up: on Windows a write cannot replace a file that is being read.
        awaitReal { first.preferences.first { it.themeMode == ThemeMode.DARK } }
        first.setHighContrast(true)
        awaitReal { first.preferences.first { it.highContrast } }
        firstScope.coroutineContext[Job]!!.cancelAndJoin()

        val (second, secondScope) = open()

        assertEquals(UserPreferences(themeMode = ThemeMode.DARK, highContrast = true), second.preferences.value)
        secondScope.cancel()
    }

    @Test
    fun `given a change when it is saved then the state emits the new value`() = runTest {
        val (repository, scope) = open()

        repository.setThemeMode(ThemeMode.LIGHT)

        val emitted = awaitReal { repository.preferences.first { it.themeMode == ThemeMode.LIGHT } }
        assertEquals(ThemeMode.LIGHT, emitted.themeMode)
        scope.cancel()
    }

    @Test
    fun `given a corrupt file when opening the repository then it falls back to the defaults`() = runTest {
        SystemFileSystem.sink(Path(dir, PREFERENCES_FILE_NAME)).buffered().use { it.writeString("not a protobuf") }

        val (repository, scope) = open()

        assertEquals(UserPreferences(), repository.preferences.value)
        scope.cancel()
    }
}
