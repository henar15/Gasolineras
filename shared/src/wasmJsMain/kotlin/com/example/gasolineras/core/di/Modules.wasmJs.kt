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
import com.example.gasolineras.core.database.WebStorageOwnership
import com.example.gasolineras.core.domain.StorageOwnership
import com.example.gasolineras.core.platform.AdsController
import com.example.gasolineras.core.platform.DisabledAdsController
import com.example.gasolineras.core.network.ClientIdentity
import com.example.gasolineras.core.platform.PlatformFeatures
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
    single<AdsController> { DisabledAdsController }
    single<StorageOwnership> { WebStorageOwnership() }
    single { PlatformFeatures(stationMaps = false) }
    single { ClientIdentity(null) }
    single {
        // Claim the tab's lock before the worker opens the database, so the tab that owns the lock gets OPFS too.
        get<StorageOwnership>()
        // No query context: there is no Dispatchers.IO on web, Room uses its default.
        Room.databaseBuilder<AppDatabase>(name = DATABASE_FILE, factory = { AppDatabaseConstructor.initialize() })
            .setDriver(WebWorkerSQLiteDriver(createWorker()))
    }
}

/**
 * The SQLite worker: the local npm package `shared/sqlite-web-worker` (SQLite WASM on OPFS through `opfs-sahpool`, so
 * no COOP/COEP headers). Webpack resolves this specifier and bundles the worker; the name must match its package.json.
 */
@OptIn(ExperimentalWasmJsInterop::class)
private fun createWorker(): Worker = js("""new Worker(new URL("sqlite-web-worker/worker.js", import.meta.url))""")
