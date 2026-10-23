package com.example.gasolineras.core.di

import androidx.datastore.core.Storage
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.example.gasolineras.core.data.NoPriceCache
import com.example.gasolineras.core.data.PriceCache
import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.AppDatabaseConstructor
import com.example.gasolineras.core.settings.PREFERENCES_FILE_NAME
import org.koin.dsl.module
import org.w3c.dom.Worker

private const val DATABASE_FILE = "gasolineras.db"

/**
 * Web: the preferences live in the browser's localStorage, there is no price cache (every start asks the network) and
 * Room talks to SQLite through a web worker. There are no directories to bind: nothing on web reads them.
 */
actual val platformModule = module {
    single<Storage<Preferences>> { WebLocalStorage(serializer = PreferencesSerializer, name = PREFERENCES_FILE_NAME) }
    single<PriceCache> { NoPriceCache }
    single {
        // No query context: there is no Dispatchers.IO on web, Room uses its default.
        Room.databaseBuilder<AppDatabase>(name = DATABASE_FILE, factory = { AppDatabaseConstructor.initialize() })
            .setDriver(WebWorkerSQLiteDriver(createWorker()))
    }
}

/** The SQLite worker. Its npm package (and so this path at runtime) arrives with the next step of the web spike. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun createWorker(): Worker = js("""new Worker(new URL("sqlite-web-worker/worker.js", import.meta.url))""")
