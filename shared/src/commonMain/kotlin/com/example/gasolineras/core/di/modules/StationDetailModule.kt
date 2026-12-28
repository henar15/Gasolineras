package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.features.stationdetail.data.HistoryRepositoryImpl
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import com.example.gasolineras.features.stationdetail.ui.StationDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val stationDetailModule = module {
    single<HistoryRepository> { HistoryRepositoryImpl(get(), get()) }
    // station id and initial fuel, then repository, exploration, history, favorites and clock.
    viewModel { (stationId: String, initialFuel: FuelType?) ->
        StationDetailViewModel(stationId, initialFuel, get(), get(), get(), get(), get()) }
}
