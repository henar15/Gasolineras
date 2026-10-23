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
import com.example.gasolineras.core.di.modules.storageReadsModule
import org.koin.core.module.Module
import org.koin.dsl.module

/** What each platform contributes: [com.example.gasolineras.core.platform.AppDirectories] and its engine. */
expect val platformModule: Module

val appModule = module {
    includes(
        coreModule,
        databaseModule,
        storageReadsModule,
        settingsModule,
        exploreModule,
        stationDetailModule,
        routeModule,
        lpgModule,
        favoritesModule,
        garageModule
    )
}
