package com.example.gasolineras.core.di

import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.di.modules.storageReadsModule
import com.example.gasolineras.core.domain.StorageReads
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertSame

/**
 * The monitor that the repositories report to is the one the rest of the app observes as [StorageReads]: one instance
 * for the whole app. That the three repositories receive it is guaranteed by their constructors (the monitor has no
 * default) together with the compile-time check and `verify()` of the whole graph.
 */
class StorageReadsWiringTest {

    @Test
    fun `given the storage reads module when StorageReads is requested then it is the same monitor the repositories get`() {
        // GIVEN
        val koin = koinApplication { modules(storageReadsModule) }.koin

        // WHEN
        val reads = koin.get<StorageReads>()
        val monitor = koin.get<ReadFailureMonitor>()

        // THEN: one instance under both types, the same on every request
        assertSame(monitor, reads)
        assertSame(reads, koin.get<StorageReads>())
        assertSame(monitor, koin.get<ReadFailureMonitor>())
    }
}
