package com.example.gasolineras.core.di.modules

import com.example.gasolineras.features.lpg.ui.LpgViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val lpgModule = module {
    viewModelOf(::LpgViewModel)
}
