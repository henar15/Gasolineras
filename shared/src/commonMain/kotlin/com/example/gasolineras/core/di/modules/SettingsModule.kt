package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.settings.SettingsRepository
import com.example.gasolineras.features.settings.ui.SettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsModule = module {
    single { SettingsRepository(get<AppDirectories>().settings) }
    viewModelOf(::SettingsViewModel)
}
