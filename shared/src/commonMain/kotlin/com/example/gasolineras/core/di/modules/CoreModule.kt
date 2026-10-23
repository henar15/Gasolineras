package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.data.PriceCache
import com.example.gasolineras.core.data.StationCache
import com.example.gasolineras.core.data.StationRepositoryImpl
import com.example.gasolineras.core.domain.ExplorationRepository
import com.example.gasolineras.core.domain.LocationRepository
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.network.RoutesApi
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.core.utils.RandomIdGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module
import kotlin.time.Clock

val coreModule = module {
    single<Clock> { Clock.System }
    single<IdGenerator> { RandomIdGenerator() }
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { createHttpClient() }
    single<LocationRepository> { LocationRepositoryImpl() }
    single<ExplorationRepository> { ExplorationRepositoryImpl() }
    single { StationApi(get()) }
    single<RoutePlanner> { RoutesApi(get()) }
    single<PriceCache> { StationCache(get<AppDirectories>().cache, get()) }
    single<StationRepository> { StationRepositoryImpl(get(), get()) }
}
