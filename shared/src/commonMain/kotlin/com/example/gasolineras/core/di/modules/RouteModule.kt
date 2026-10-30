package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.features.route.ui.RouteViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val routeModule = module {
    viewModel { (initialFuel: FuelType) -> RouteViewModel(get(), get(), get(), get(), get(), initialFuel) }
}
