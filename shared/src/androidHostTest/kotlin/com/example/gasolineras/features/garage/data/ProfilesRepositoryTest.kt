package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.testing.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfilesRepositoryTest {
    private var database: AppDatabase? = null

    @AfterTest
    fun closeDatabase() {
        database?.close()
    }

    private fun TestScope.createRepository(prefix: String = "p"): ProfilesRepositoryImpl {
        var next = 0
        val created = createInMemoryDatabase(UnconfinedTestDispatcher(testScheduler))
        database = created
        return ProfilesRepositoryImpl(created.profileDao(), IdGenerator { "$prefix${next++}" }, ReadFailureMonitor())
    }

    private suspend fun ProfilesRepositoryImpl.current(): Profiles = profiles.first()

    @Test
    fun `given an empty database when the profiles are first read then there is exactly one active default profile`() =
        runTest {
            // GIVEN
            val repository = createRepository()

            // WHEN
            val profiles = repository.current()

            // THEN
            assertEquals(1, profiles.items.size)
            assertEquals("p0", profiles.activeId)
            assertEquals(SortOrder.BEST, profiles.active.search.sortOrder)
            assertEquals(Vehicle(), profiles.active.vehicle)
        }

    @Test
    fun `given the profiles are read several times when the database was empty then the default is created once`() =
        runTest {
            // GIVEN
            val repository = createRepository()
            repository.current()

            // WHEN
            repository.current()

            // THEN
            assertEquals(listOf("p0"), repository.current().items.map { it.id })
        }

    @Test
    fun `given a new car when it is created and activated then a re-read returns it as the active one`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }
        val vehicle = Vehicle(
            tankLiters = 80, consumptionL100 = 7.5, bifuelLpg = true, baseFuel = FuelType.GASOLINE_98_E5,
            lpgTankLiters = 55, lpgConsumptionL100 = 9.5
        )
        val search = SearchPreferences(FuelType.DIESEL_A, SortOrder.PRICE, radiusKm = null, brands = setOf("REPSOL", "BP"))

        // WHEN
        val id = repository.createAndActivate("Furgo", VehicleType.VAN, vehicle, search)

        // THEN
        val profiles = repository.current()
        assertEquals(listOf("p0", id), profiles.items.map { it.id })
        assertEquals(id, profiles.activeId)
        assertEquals(VehicleProfile(id, "Furgo", VehicleType.VAN, vehicle, search), profiles.active)
    }

    @Test
    fun `given a car when it is created and activated then the profiles are emitted once with the final state`() =
        runTest {
            // GIVEN
            val repository = createRepository().also { it.current() }
            val emissions = mutableListOf<Profiles>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.profiles.toList(emissions) }
            runCurrent()
            val before = emissions.size

            // WHEN
            val id = repository.createAndActivate("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
            runCurrent()

            // THEN: no intermediate state with the new car inactive
            val afterwards = emissions.drop(before)
            assertTrue(afterwards.isNotEmpty())
            assertTrue(afterwards.all { it.activeId == id }, afterwards.toString())
        }

    @Test
    fun `given a car when its profile is refreshed and activated then it is emitted active already updated`() =
        runTest {
            // GIVEN
            val repository = createRepository().also { it.current() }
            val other = repository.createAndActivate("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
            repository.activate("p0")
            val emissions = mutableListOf<Profiles>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.profiles.toList(emissions) }
            runCurrent()
            val before = emissions.size
            val updated = repository.current().items.first { it.id == other }
                .copy(search = SearchPreferences(FuelType.DIESEL_A, SortOrder.DISTANCE, radiusKm = 25))

            // WHEN
            repository.refreshAndActivate(updated)
            runCurrent()

            // THEN: the car is never active with its old search, nor updated without being active
            val afterwards = emissions.drop(before)
            assertTrue(afterwards.isNotEmpty())
            assertTrue(afterwards.all { it.activeId == other && it.active.search == updated.search }, afterwards.toString())
        }

    @Test
    fun `given a stored car when it is refreshed then the changes stay and its place and active flag do not move`() =
        runTest {
            // GIVEN
            val repository = createRepository().also { it.current() }
            val second = repository.createAndActivate("Dos", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
            repository.createAndActivate("Tres", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
            repository.activate("p0")

            // WHEN
            repository.refresh(repository.current().items.first { it.id == second }.copy(name = "Dos bis"))

            // THEN
            val profiles = repository.current()
            assertEquals(listOf("p0", second, "p2"), profiles.items.map { it.id })
            assertEquals("Dos bis", profiles.items[1].name)
            assertEquals("p0", profiles.activeId)
        }

    @Test
    fun `given a car that does not exist when it is refreshed then it is not created`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }
        val ghost = repository.current().active.copy(id = "ghost")

        // WHEN
        repository.refresh(ghost)

        // THEN
        assertEquals(listOf("p0"), repository.current().items.map { it.id })
    }

    @Test
    fun `given an unknown id when activating then the active car does not change`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }

        // WHEN
        repository.activate("ghost")

        // THEN
        assertEquals("p0", repository.current().activeId)
    }

    @Test
    fun `given a single profile when deleting it then it is kept`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }

        // WHEN
        val deleted = repository.delete("p0")

        // THEN
        assertFalse(deleted)
        assertEquals(1, repository.current().items.size)
    }

    @Test
    fun `given the active profile when deleting it then the first remaining one becomes active`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }
        val another = repository.createAndActivate("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))

        // WHEN
        val deleted = repository.delete(another)

        // THEN
        assertTrue(deleted)
        assertEquals("p0", repository.current().activeId)
    }

    @Test
    fun `given an inactive profile when deleting it then the active one stays`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }
        val another = repository.createAndActivate("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
        repository.activate("p0")

        // WHEN
        repository.delete(another)

        // THEN
        assertEquals(listOf("p0"), repository.current().items.map { it.id })
        assertEquals("p0", repository.current().activeId)
    }

    @Test
    fun `given a padded long name when saving then it is trimmed and limited and a blank one gets the default`() =
        runTest {
            // GIVEN
            val repository = createRepository().also { it.current() }

            // WHEN
            val long = repository.createAndActivate(
                "   " + "x".repeat(40) + "  ", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG)
            )
            val blank = repository.createAndActivate("   ", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))

            // THEN
            val items = repository.current().items
            assertEquals(MAX_PROFILE_NAME_LENGTH, items.first { it.id == long }.name.length)
            assertEquals("Mi coche", items.first { it.id == blank }.name)
        }

    @Test
    fun `given a closed database when a car is created then a storage failure is thrown`() = runTest {
        // GIVEN
        val repository = createRepository().also { it.current() }
        repository.current()
        database?.close()

        // WHEN & THEN
        assertFailsWith<AppError.StorageFailure> {
            repository.createAndActivate("Otro", VehicleType.CAR, Vehicle(), SearchPreferences(FuelType.LPG))
        }
    }
}
