package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.domain.StorageReads
import org.koin.dsl.module

/**
 * The one monitor of the reads of the user's data: the repositories report to it as [ReadFailureMonitor], the rest of
 * the app observes it as [StorageReads] (same instance).
 */
val storageReadsModule = module {
    single { ReadFailureMonitor() }
    single<StorageReads> { get<ReadFailureMonitor>() }
}
