package com.example.gasolineras.core.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform

/**
 * Starts the dependency graph once. It lives in `commonMain` of the same module as every definition so that the
 * Koin compiler plugin validates the whole graph at build time (also for iOS).
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        config?.invoke(this)
        modules(appModule, platformModule)
    }
}
