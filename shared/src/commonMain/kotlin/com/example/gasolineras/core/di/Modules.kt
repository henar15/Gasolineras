package com.example.gasolineras.core.di

import com.example.gasolineras.core.di.modules.coreModule
import com.example.gasolineras.core.di.modules.databaseModule
import com.example.gasolineras.core.di.modules.exploreModule
import com.example.gasolineras.core.di.modules.favoritesModule
import com.example.gasolineras.core.di.modules.garageModule
import com.example.gasolineras.core.di.modules.lpgModule
import com.example.gasolineras.core.di.modules.routeModule
import com.example.gasolineras.core.di.modules.settingsModule
import com.example.gasolineras.core.di.modules.stationDetailModule
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * What each platform contributes: [com.example.gasolineras.core.platform.AppDirectories], the preferences storage, the
 * price cache ([com.example.gasolineras.core.data.PriceCache]: files on Android and iOS, none on web) and the database
 * builder.
 */
expect val platformModule: Module

val appModule = module {
    includes(
        coreModule,
        databaseModule,
        settingsModule,
        exploreModule,
        stationDetailModule,
        routeModule,
        lpgModule,
        favoritesModule,
        garageModule
    )
}
