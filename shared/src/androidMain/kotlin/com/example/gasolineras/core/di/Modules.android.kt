package com.example.gasolineras.core.di

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.gasolineras.core.data.PriceCache
import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.SoleStorageOwner
import com.example.gasolineras.core.domain.StorageOwnership
import com.example.gasolineras.core.platform.AdsActivityTracker
import com.example.gasolineras.core.platform.AdsConfig
import com.example.gasolineras.core.platform.AdsController
import com.example.gasolineras.core.platform.AndroidAdsSdk
import com.example.gasolineras.core.platform.AndroidNativeAds
import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.platform.DefaultAdsController
import com.example.gasolineras.core.platform.DisabledAdsController
import com.example.gasolineras.core.network.ClientIdentity
import com.example.gasolineras.core.platform.PlatformFeatures
import com.example.gasolineras.core.settings.preferencesStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import okio.FileSystem
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

private const val DATABASE_FILE = "gasolineras.db"

actual val platformModule = module {
    single {
        val context = androidContext()
        AppDirectories(cache = context.cacheDir.absolutePath, settings = context.filesDir.absolutePath)
    }
    single { preferencesStorage(FileSystem.SYSTEM, get<AppDirectories>().settings) }
    single<PriceCache> { StationCache(get<AppDirectories>().cache, get()) }
    single {
        Room.databaseBuilder<AppDatabase>(
            context = androidContext(),
            name = "${get<AppDirectories>().settings}/$DATABASE_FILE"
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
    }
    // Ads. The Koin compiler plugin checks these bindings when Android compiles; AppModuleGraphTest covers appModule only.
    single { AdsConfig.fromManifest(androidContext()) }
    // Registers its lifecycle callbacks on creation: GasolinerasApplication.onCreate instantiates it with get().
    single { AdsActivityTracker(androidApplication()) }
    single<AdsController> {
        val config = get<AdsConfig>()
        if (config.enabled) {
            DefaultAdsController(AndroidAdsSdk(androidContext(), config, get()), get<CoroutineScope>())
        } else {
            DisabledAdsController
        }
    }
    single { AndroidNativeAds(get()) }
    single<StorageOwnership> { SoleStorageOwner }
    single { PlatformFeatures(stationMaps = true) }
    single { ClientIdentity(ClientIdentity.NATIVE_USER_AGENT) }
}
