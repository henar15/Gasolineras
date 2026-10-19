package com.example.gasolineras.core.di

import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.features.favorites.domain.FavoritesRepository
import com.example.gasolineras.features.garage.domain.ProfilesRepository
import com.example.gasolineras.features.garage.domain.RefuelsRepository
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository

/**
 * Transitional bundle: the screens that do not have a ViewModel yet still receive their repositories from here. It
 * shrinks feature by feature (Phases 7-8) until it disappears.
 */
class AppDependencies(
    val repository: StationRepository,
    val history: HistoryRepository,
    val routes: RoutePlanner,
    val favorites: FavoritesRepository,
    val refuels: RefuelsRepository,
    val profiles: ProfilesRepository
)
