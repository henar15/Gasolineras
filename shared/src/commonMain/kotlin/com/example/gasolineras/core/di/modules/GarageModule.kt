package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.features.garage.data.ProfilesRepositoryImpl
import com.example.gasolineras.features.garage.data.RefuelsRepositoryImpl
import com.example.gasolineras.features.garage.domain.ProfilesRepository
import com.example.gasolineras.features.garage.domain.RefuelsRepository
import com.example.gasolineras.features.garage.ui.GarageViewModel
import com.example.gasolineras.features.garage.ui.ProfileEditorViewModel
import com.example.gasolineras.features.garage.ui.RefuelsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val garageModule = module {
    single<RefuelsRepository> { RefuelsRepositoryImpl(get<AppDirectories>().settings) }
    single<ProfilesRepository> { ProfilesRepositoryImpl(get<AppDirectories>().settings, get(), get()) }
    viewModelOf(::GarageViewModel)
    viewModelOf(::RefuelsViewModel)
    viewModel { (profileId: String?, startBifuel: Boolean) -> ProfileEditorViewModel(get(), profileId, startBifuel) }
}
