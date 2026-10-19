package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.data.StationRepositoryImpl
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.network.RoutesApi
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import com.example.gasolineras.core.platform.AppDirectories
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module
import kotlin.time.Clock

val coreModule = module {
    single<Clock> { Clock.System }
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { createHttpClient() }
    single { StationApi(get()) }
    single<RoutePlanner> { RoutesApi(get()) }
    single {
        val clock = get<Clock>()
        StationCache(get<AppDirectories>().cache, nowMs = { clock.now().toEpochMilliseconds() })
    }
    single<StationRepository> { StationRepositoryImpl(get(), get()) }
}
