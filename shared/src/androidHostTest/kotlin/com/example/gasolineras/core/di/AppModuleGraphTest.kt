package com.example.gasolineras.core.di

import androidx.lifecycle.SavedStateHandle
import androidx.room3.RoomDatabase
import com.example.gasolineras.core.data.PriceCache
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.StorageOwnership
import com.example.gasolineras.core.network.ClientIdentity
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
        // provides, and the runtime parameters of RouteViewModel and ProfileEditorViewModel, are declared as
        // external types.

        // WHEN & THEN: verify() throws on the first definition nobody provides
        appModule.verify(
            extraTypes = listOf(
                FuelType::class,
                Boolean::class,
                SavedStateHandle::class,
                HttpClientEngine::class,
                Storage::class,
                PriceCache::class,
                ClientIdentity::class,
                StorageOwnership::class,
                RoomDatabase.Builder::class
            )
        )
    }
}
