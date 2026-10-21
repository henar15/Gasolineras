package com.example.gasolineras.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.core.Storage
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.emptyPreferences
import co.touchlab.kermit.Logger
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.coroutines.CoroutineContext

const val PREFERENCES_FILE_NAME = "user_preferences.preferences_pb"

private val log = Logger.withTag("Preferences")

/** okio only exposes `FileSystem.SYSTEM` per platform, so each platform module passes it in. */
fun preferencesStorage(fileSystem: FileSystem, directoryPath: String): Storage<Preferences> =
    OkioStorage(
        fileSystem = fileSystem,
        serializer = PreferencesSerializer,
        producePath = { "$directoryPath/$PREFERENCES_FILE_NAME".toPath() }
    )

/**
 * DataStore needs exactly one instance per file: bind the result as a Koin single. A corrupted file is replaced by the
 * defaults: rethrowing would fail every write until the app data was cleared. [context] must carry the app-scope Job.
 */
fun createPreferencesDataStore(storage: Storage<Preferences>, context: CoroutineContext): DataStore<Preferences> =
    DataStore.Builder(storage = storage, context = context)
        .setCorruptionHandler(
            ReplaceFileCorruptionHandler { e ->
                log.e(e) { "Preferences file corrupted, starting from the defaults" }
                emptyPreferences()
            }
        )
        .build()
