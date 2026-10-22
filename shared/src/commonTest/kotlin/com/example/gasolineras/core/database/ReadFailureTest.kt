package com.example.gasolineras.core.database

import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.INITIAL_PROFILE_NAME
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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the user's data repositories do when Room cannot be read (corrupt file, full disk): nothing crashes. */
class ReadFailureTest {

    private val broken = IllegalStateException("database disk image is malformed")

    private fun <T> failingBeforeAnyValue(): Flow<T> = flow { throw broken }

    private fun <T> failingAfter(value: T): Flow<T> = flow {
        emit(value)
        throw broken
    }

    @Test
    fun `given a read that fails before any value when reading then the fallback is emitted and the flow ends`() =
        runTest {
            // GIVEN
            val source = failingBeforeAnyValue<List<Int>>()

            // WHEN
            val values = source.reading("numbers") { emptyList() }.toList()

            // THEN
            assertEquals(listOf(emptyList()), values)
        }

    @Test
    fun `given a read that fails after a value when reading then the last value stays and nothing more is emitted`() =
        runTest {
            // GIVEN
            val source = failingAfter(listOf(1, 2))

            // WHEN
            val values = source.reading("numbers") { emptyList() }.toList()

            // THEN: no fallback over real data
            assertEquals(listOf(listOf(1, 2)), values)
        }

    @Test
    fun `given the collector is cancelled while reading then no fallback is emitted`() = runTest {
        // GIVEN: a read that never answers
        val received = mutableListOf<Int>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            flow<Int> { awaitCancellation() }.reading("numbers") { 0 }.toList(received)
        }

        // WHEN
        job.cancelAndJoin()

        // THEN
        assertTrue(received.isEmpty())
        assertTrue(job.isCancelled)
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
            val lists: List<List<Favorite>> = FavoritesRepositoryImpl(dao).items.toList()

            // THEN
            assertEquals(listOf(emptyList()), lists)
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
            val lists = RefuelsRepositoryImpl(dao).items.toList()

            // THEN
            assertEquals(listOf(emptyList()), lists)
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
            val repository = ProfilesRepositoryImpl(dao, IdGenerator { "id-${counter++}" })

            // WHEN: two screens collect the cars
            val first = repository.profiles.toList()
            val second = repository.profiles.toList()

            // THEN: one car, the active one, with the same id for both (ids must match across screens)
            assertEquals(1, first.size)
            assertEquals(first, second)
            assertEquals(first.single().active.id, first.single().activeId)
            assertEquals(INITIAL_PROFILE_NAME, first.single().active.name)
            assertEquals(1, first.single().items.size)
        }
}
