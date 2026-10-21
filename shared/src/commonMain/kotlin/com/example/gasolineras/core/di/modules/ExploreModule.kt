package com.example.gasolineras.core.di.modules

import com.example.gasolineras.features.explore.ui.ExploreViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val exploreModule = module {
    // repository, planner, profiles, refuels, location, exploration and clock (the calculation dispatcher keeps its default).
    viewModel { ExploreViewModel(get(), get(), get(), get(), get(), get(), get()) }
}
