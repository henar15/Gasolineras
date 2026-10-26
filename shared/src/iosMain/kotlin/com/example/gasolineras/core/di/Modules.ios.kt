package com.example.gasolineras.core.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.gasolineras.core.data.PriceCache
import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.SoleStorageOwner
import com.example.gasolineras.core.database.AppDatabaseConstructor
import com.example.gasolineras.core.domain.StorageOwnership
import com.example.gasolineras.core.platform.AdsController
import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.platform.DisabledAdsController
import com.example.gasolineras.core.network.ClientIdentity
import com.example.gasolineras.core.platform.PlatformFeatures
import com.example.gasolineras.core.settings.preferencesStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private const val DATABASE_FILE = "gasolineras.db"

actual val platformModule = module {
    single { AppDirectories(cache = directoryPath(NSCachesDirectory), settings = directoryPath(NSDocumentDirectory)) }
    single { preferencesStorage(FileSystem.SYSTEM, get<AppDirectories>().settings) }
    single<PriceCache> { StationCache(get<AppDirectories>().cache, get()) }
    single<AdsController> { DisabledAdsController }
    single<StorageOwnership> { SoleStorageOwner }
    single { PlatformFeatures(stationMaps = true) }
    single { ClientIdentity(ClientIdentity.NATIVE_USER_AGENT) }
    single {
        Room.databaseBuilder<AppDatabase>(
            name = "${get<AppDirectories>().settings}/$DATABASE_FILE",
            factory = { AppDatabaseConstructor.initialize() }
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
    }
}

private fun directoryPath(type: ULong): String =
    NSSearchPathForDirectoriesInDomains(type, NSUserDomainMask, true).first() as String
