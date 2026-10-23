package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.INITIAL_PROFILE_NAME
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.features.favorites.data.FavoriteDao
import com.example.gasolineras.features.favorites.data.FavoriteEntity
import com.example.gasolineras.features.favorites.data.FavoritesRepositoryImpl
import com.example.gasolineras.features.garage.data.ProfileDao
import com.example.gasolineras.features.garage.data.ProfileEntity
import com.example.gasolineras.features.garage.data.ProfilesRepositoryImpl
import com.example.gasolineras.features.garage.data.RefuelDao
import com.example.gasolineras.features.garage.data.RefuelEntity
import com.example.gasolineras.features.garage.data.RefuelsRepositoryImpl
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the user's data repositories do when Room cannot be read (corrupt file, full disk): nothing crashes, the user
 * is warned, and a retry reads the data again.
 */
class ReadFailureTest {

    private val broken = IllegalStateException("database disk image is malformed")

    private fun <T> failingBeforeAnyValue(): Flow<T> = flow { throw broken }

    /** A read that fails or works depending on the switches, as Room does with a corrupt or repaired file. */
    private class SwitchableSource(private val value: Int = REAL_VALUE) {
        var broken = false
        var failsAfterValue = false

        fun flow(): Flow<Int> = flow {
            check(!broken) { "database disk image is malformed" }
            emit(value)
            check(!failsAfterValue) { "database disk image is malformed" }
            awaitCancellation()
        }
    }

    private class Collection(val received: List<Int>, val job: Job)

    private fun TestScope.collecting(source: Flow<Int>): Collection {
        val received = mutableListOf<Int>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { source.collect { received += it } }
        return Collection(received, job)
    }

    @Test
    fun `given a read that fails before any value when reading then the fallback is emitted and the failure reported`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val source = SwitchableSource().apply { broken = true }

            // WHEN
            val collection = collecting(source.flow().reading("numbers", monitor) { FALLBACK })

            // THEN: the screens leave their loading state and the user is warned
            assertEquals(listOf(FALLBACK), collection.received)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)
            assertTrue(collection.job.isActive)
        }

    @Test
    fun `given a failed read when the retry finds it fixed then the real value arrives and the failure clears`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val source = SwitchableSource().apply { broken = true }
            val collection = collecting(source.flow().reading("numbers", monitor) { FALLBACK })

            // WHEN
            source.broken = false
            monitor.retry()

            // THEN: the real data replaces the fallback and nobody is warned any more
            assertEquals(listOf(FALLBACK, REAL_VALUE), collection.received)
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given a failed read when the retry still fails then the failure stays and the fallback is not repeated`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val source = SwitchableSource().apply { broken = true }
            val collection = collecting(source.flow().reading("numbers", monitor) { FALLBACK })

            // WHEN
            monitor.retry()

            // THEN
            assertEquals(listOf(FALLBACK), collection.received)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN: a later retry finds it fixed
            source.broken = false
            monitor.retry()

            // THEN
            assertEquals(listOf(FALLBACK, REAL_VALUE), collection.received)
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given a read that fails after a value when reading then the last value stays and the failure is reported`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val source = SwitchableSource().apply { failsAfterValue = true }

            // WHEN
            val collection = collecting(source.flow().reading("numbers", monitor) { FALLBACK })

            // THEN: no fallback over real data, but the user is warned
            assertEquals(listOf(REAL_VALUE), collection.received)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)
            assertTrue(collection.job.isActive)
        }

    @Test
    fun `given two reads failing when only one recovers then the failure stays until the other recovers`() =
        runTest {
            // GIVEN: two collectors share the monitor and both reads are broken
            val monitor = ReadFailureMonitor()
            val first = SwitchableSource(value = 1).apply { broken = true }
            val second = SwitchableSource(value = 2).apply { broken = true }
            collecting(first.flow().reading("first", monitor) { FALLBACK })
            collecting(second.flow().reading("second", monitor) { FALLBACK })
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN: the first one is fixed
            first.broken = false
            monitor.retry()

            // THEN: the second is still broken, so the warning stays
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN: the second one is fixed too
            second.broken = false
            monitor.retry()

            // THEN
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given a collector cancelled while waiting for the retry then its failure is withdrawn`() = runTest {
        // GIVEN
        val monitor = ReadFailureMonitor()
        val source = SwitchableSource().apply { broken = true }
        val collection = collecting(source.flow().reading("numbers", monitor) { FALLBACK })
        assertIs<AppError.StorageReadFailure>(monitor.failure.value)

        // WHEN: the screen that was reading goes away
        collection.job.cancelAndJoin()

        // THEN: nobody is reading, so there is nothing to warn about
        assertNull(monitor.failure.value)
    }

    @Test
    fun `given the collector is cancelled while reading then no fallback is emitted`() = runTest {
        // GIVEN: a read that never answers
        val monitor = ReadFailureMonitor()
        val received = mutableListOf<Int>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            flow<Int> { awaitCancellation() }.reading("numbers", monitor) { 0 }.toList(received)
        }

        // WHEN
        job.cancelAndJoin()

        // THEN
        assertTrue(received.isEmpty())
        assertTrue(job.isCancelled)
        assertNull(monitor.failure.value)
    }

    @Test
    fun `given a read that completes normally when reading then the flow completes and nobody is warned`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()

            // WHEN
            val values = flowOf(1, 2).reading("numbers", monitor) { FALLBACK }.toList()

            // THEN
            assertEquals(listOf(1, 2), values)
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given favorites that cannot be read when observing then the list is empty and the app keeps running`() =
        runTest {
            // GIVEN
            val dao = object : FavoriteDao {
                override fun observeAll(): Flow<List<FavoriteEntity>> = failingBeforeAnyValue()
                override suspend fun count(id: String): Int = 0
                override suspend fun insert(favorite: FavoriteEntity) = Unit
                override suspend fun update(favorite: FavoriteEntity) = Unit
                override suspend fun delete(id: String) = Unit
            }

            // WHEN
            val list: List<Favorite> = FavoritesRepositoryImpl(dao, ReadFailureMonitor()).items.first()

            // THEN
            assertEquals(emptyList(), list)
        }

    @Test
    fun `given refuels that cannot be read when observing then the list is empty and the app keeps running`() =
        runTest {
            // GIVEN
            val dao = object : RefuelDao {
                override fun observeAll(): Flow<List<RefuelEntity>> = failingBeforeAnyValue()
                override suspend fun insert(refuel: RefuelEntity) = Unit
                override suspend fun delete(id: String) = Unit
            }

            // WHEN
            val list = RefuelsRepositoryImpl(dao, ReadFailureMonitor()).items.first()

            // THEN
            assertEquals(emptyList(), list)
        }

    @Test
    fun `given cars that cannot be read when observing then the same default car is offered to every collector`() =
        runTest {
            // GIVEN: reading and seeding both fail, as on a corrupt file
            val dao = object : ProfileDao {
                override fun observeAll(): Flow<List<ProfileEntity>> = failingBeforeAnyValue()
                override suspend fun count(): Int = throw broken
                override suspend fun find(id: String): ProfileEntity? = null
                override suspend fun lastPosition(): Int = 0
                override suspend fun firstId(): String? = null
                override suspend fun insert(profile: ProfileEntity) = Unit
                override suspend fun update(profile: ProfileEntity) = Unit
                override suspend fun delete(id: String) = Unit
                override suspend fun setActive(id: String) = Unit
            }
            var counter = 0
            val monitor = ReadFailureMonitor()
            val repository = ProfilesRepositoryImpl(dao, IdGenerator { "id-${counter++}" }, monitor)

            // WHEN: two screens collect the cars
            val first = repository.profiles.first()
            val second = repository.profiles.first()

            // THEN: one car, the active one, with the same id for both (ids must match across screens)
            assertEquals(first, second)
            // AND: cancelling each collector during the fallback emission withdrew its failure token
            assertNull(monitor.failure.value)
            assertEquals(first.active.id, first.activeId)
            assertEquals(INITIAL_PROFILE_NAME, first.active.name)
            assertEquals(1, first.items.size)
        }

    private companion object {
        const val REAL_VALUE = 7
        const val FALLBACK = -1
    }
}
