package com.example.gasolineras.core.di.modules

import com.example.gasolineras.features.stationdetail.data.HistoryRepositoryImpl
import com.example.gasolineras.features.stationdetail.domain.HistoryRepository
import org.koin.dsl.module

val stationDetailModule = module {
    single<HistoryRepository> { HistoryRepositoryImpl(get()) }
}
