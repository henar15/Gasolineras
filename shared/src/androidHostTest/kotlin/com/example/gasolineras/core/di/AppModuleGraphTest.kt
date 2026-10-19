package com.example.gasolineras.core.di

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.platform.AppDirectories
import androidx.datastore.core.Storage
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify
import kotlin.test.Test

@OptIn(KoinExperimentalAPI::class)
class AppModuleGraphTest {

    @Test
    fun `given the application module when the graph is verified then every dependency can be resolved`() {
        // GIVEN: the platform module cannot be built here (its Android half needs a real Context), so what it
        // provides, and the runtime parameter of RouteViewModel, are declared as external types.

        // WHEN & THEN: verify() throws on the first definition nobody provides
        appModule.verify(extraTypes = listOf(AppDirectories::class, FuelType::class, HttpClientEngine::class, Storage::class, Function0::class))
    }
}
