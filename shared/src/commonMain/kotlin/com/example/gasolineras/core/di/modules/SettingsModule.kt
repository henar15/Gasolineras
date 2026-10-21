package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.domain.UserPreferencesRepository
import com.example.gasolineras.core.settings.UserPreferencesRepositoryImpl
import com.example.gasolineras.core.settings.createPreferencesDataStore
import com.example.gasolineras.features.settings.ui.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsModule = module {
    single { createPreferencesDataStore(get(), get<CoroutineScope>().coroutineContext) }
    single<UserPreferencesRepository> { UserPreferencesRepositoryImpl(get(), get()) }
    viewModelOf(::SettingsViewModel)
}
