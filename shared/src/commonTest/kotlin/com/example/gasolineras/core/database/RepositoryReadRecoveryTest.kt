package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.features.favorites.data.FavoritesRepositoryImpl
import com.example.gasolineras.features.favorites.data.toEntity
import com.example.gasolineras.features.garage.data.ProfilesRepositoryImpl
import com.example.gasolineras.features.garage.data.RefuelsRepositoryImpl
import com.example.gasolineras.features.garage.data.toEntity
import com.example.gasolineras.testing.SwitchableFavoriteDao
import com.example.gasolineras.testing.SwitchableProfileDao
import com.example.gasolineras.testing.SwitchableRefuelDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * The three repositories of the user's data report a broken read to the monitor they are given, and recover when the
 * monitor is asked to retry. The monitor is shared: one warning for all of them.
 */
class RepositoryReadRecoveryTest {

    private val favorite = Favorite("f1", "Repsol", "LEON", "24", FuelType.DIESEL_A, null, false)
    private val refuel = Refuel("r1", 1_000L, FuelType.DIESEL_A, 40.0, 1.5)

    private fun <T> TestScope.collecting(source: Flow<T>): List<T> {
        val received = mutableListOf<T>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { source.collect { received += it } }
        return received
    }

    @Test
    fun `given a favorites read that fails when collecting then the given monitor is warned and the list is empty`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val dao = SwitchableFavoriteDao().apply { broken = true }

            // WHEN
            val received = collecting(FavoritesRepositoryImpl(dao, monitor).items)

            // THEN
            assertEquals(listOf(emptyList<Favorite>()), received)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)
        }

    @Test
    fun `given a failed favorites read when the retry finds it fixed then the real favorites arrive and the warning clears`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val dao = SwitchableFavoriteDao().apply {
                broken = true
                rows.value = listOf(favorite.toEntity())
            }
            val received = collecting(FavoritesRepositoryImpl(dao, monitor).items)

            // WHEN
            dao.broken = false
            monitor.retry()

            // THEN
            assertEquals(listOf(emptyList(), listOf(favorite)), received)
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given a failed refuels read when the retry finds it fixed then the real refuels arrive and the warning clears`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val dao = SwitchableRefuelDao().apply {
                broken = true
                rows.value = listOf(refuel.toEntity())
            }
            val received = collecting(RefuelsRepositoryImpl(dao, monitor).items)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN
            dao.broken = false
            monitor.retry()

            // THEN
            assertEquals(listOf(emptyList(), listOf(refuel)), received)
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given favorites and refuels failing on one monitor when only one is fixed then the warning stays until both are`() =
        runTest {
            // GIVEN: both repositories report to the same monitor
            val monitor = ReadFailureMonitor()
            val favoritesDao = SwitchableFavoriteDao().apply { broken = true }
            val refuelsDao = SwitchableRefuelDao().apply { broken = true }
            collecting(FavoritesRepositoryImpl(favoritesDao, monitor).items)
            collecting(RefuelsRepositoryImpl(refuelsDao, monitor).items)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN: favorites are fixed
            favoritesDao.broken = false
            monitor.retry()

            // THEN: refuels still fail, so the one warning stays
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN: refuels are fixed too
            refuelsDao.broken = false
            monitor.retry()

            // THEN
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given a cars read that fails when collecting then the default car is offered once and the monitor is warned`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val dao = SwitchableProfileDao().apply { broken = true }
            var counter = 0

            // WHEN
            val received = collecting(ProfilesRepositoryImpl(dao, IdGenerator { "id-${counter++}" }, monitor).profiles)

            // THEN: one default car that is not stored
            assertEquals(1, received.size)
            assertEquals(1, received.single().items.size)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)
            assertEquals(emptyList(), dao.rows.value)
        }

    @Test
    fun `given a failed cars read when the retry finds it fixed then the seeding runs again and the real cars arrive`() =
        runTest {
            // GIVEN: the table is empty and unreadable, so the first attempt to seed the default car fails
            val monitor = ReadFailureMonitor()
            val dao = SwitchableProfileDao().apply { broken = true }
            var counter = 0
            val received = collecting(ProfilesRepositoryImpl(dao, IdGenerator { "id-${counter++}" }, monitor).profiles)
            val fallback: Profiles = received.single()
            assertEquals(1, dao.countCalls)

            // WHEN
            dao.broken = false
            monitor.retry()

            // THEN: the seeding checked the table again, stored the default car and the stored car is what arrives
            assertEquals(2, dao.countCalls)
            val stored = dao.rows.value.single()
            assertEquals(2, received.size)
            assertEquals(stored.id, received.last().activeId)
            assertNotEquals(fallback.activeId, received.last().activeId)
            assertNull(monitor.failure.value)
        }

    @Test
    fun `given a failed cars read when the retry still fails then the warning stays and no second fallback is offered`() =
        runTest {
            // GIVEN
            val monitor = ReadFailureMonitor()
            val dao = SwitchableProfileDao().apply { broken = true }
            var counter = 0
            val received = collecting(ProfilesRepositoryImpl(dao, IdGenerator { "id-${counter++}" }, monitor).profiles)

            // WHEN
            monitor.retry()

            // THEN: tried again (seeding repeated), still failing, still one fallback
            assertEquals(2, dao.countCalls)
            assertEquals(1, received.size)
            assertIs<AppError.StorageReadFailure>(monitor.failure.value)

            // WHEN: a later retry finds it fixed
            dao.broken = false
            monitor.retry()

            // THEN
            assertEquals(2, received.size)
            assertNull(monitor.failure.value)
        }
}
