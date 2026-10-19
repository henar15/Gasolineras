package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.features.favorites.data.FavoritesRepositoryImpl
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import com.example.gasolineras.features.favorites.ui.FavoritesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val favoritesModule = module {
    single<FavoritesRepository> { FavoritesRepositoryImpl(get<AppDirectories>().settings) }
    viewModelOf(::FavoritesViewModel)
}
