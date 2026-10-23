package com.example.gasolineras.features.favorites.data

import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.testing.createInMemoryDatabase
import com.example.gasolineras.testing.testStation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FavoritesRepositoryTest {
    private var database: AppDatabase? = null

    @AfterTest
    fun closeDatabase() {
        database?.close()
    }

    private fun TestScope.createRepository(): FavoritesRepositoryImpl {
        val created = createInMemoryDatabase(UnconfinedTestDispatcher(testScheduler))
        database = created
        return FavoritesRepositoryImpl(created.favoriteDao(), ReadFailureMonitor())
    }

    @Test
    fun `given a station that is not a favorite when toggled then it is added with its data and the fuel`() = runTest {
        // GIVEN
        val repository = createRepository()
        val station = testStation(id = "7", brandLabel = "Repsol", locality = "LEON", provinceId = "24")

        // WHEN
        repository.toggle(station, FuelType.DIESEL_A)

        // THEN
        assertEquals(
            listOf(Favorite("7", "Repsol", "LEON", "24", FuelType.DIESEL_A)),
            repository.items.first()
        )
    }

    @Test
    fun `given a station without brand label when toggled then the generic name is stored`() = runTest {
        // GIVEN
        val repository = createRepository()

        // WHEN
        repository.toggle(testStation(id = "7", brandLabel = ""), FuelType.DIESEL_A)

        // THEN
        assertEquals("Gasolinera", repository.items.first().single().name)
    }

    @Test
    fun `given a favorite station when toggled again then it is removed`() = runTest {
        // GIVEN
        val repository = createRepository()
        val station = testStation(id = "7")
        repository.toggle(station, FuelType.DIESEL_A)

        // WHEN
        repository.toggle(station, FuelType.DIESEL_A)

        // THEN
        assertEquals(emptyList(), repository.items.first())
    }

    @Test
    fun `given several favorites when they are listed then they keep the order they were added in`() = runTest {
        // GIVEN
        val repository = createRepository()

        // WHEN
        listOf("z", "a", "m").forEach { repository.toggle(testStation(id = it), FuelType.DIESEL_A) }

        // THEN
        assertEquals(listOf("z", "a", "m"), repository.items.first().map { it.id })
    }

    @Test
    fun `given a favorite when its alert is refreshed then the threshold and flag are stored`() = runTest {
        // GIVEN
        val repository = createRepository()
        repository.toggle(testStation(id = "7"), FuelType.DIESEL_A)
        val stored = repository.items.first().single()

        // WHEN
        repository.refresh(stored.copy(threshold = 1.45, notified = true))

        // THEN
        assertEquals(stored.copy(threshold = 1.45, notified = true), repository.items.first().single())
    }

    @Test
    fun `given a favorite removed meanwhile when it is refreshed then nothing comes back`() = runTest {
        // GIVEN
        val repository = createRepository()
        repository.toggle(testStation(id = "7"), FuelType.DIESEL_A)
        val stored = repository.items.first().single()
        repository.removeItem("7")

        // WHEN
        repository.refresh(stored.copy(notified = true))

        // THEN
        assertEquals(emptyList(), repository.items.first())
    }

    @Test
    fun `given a closed database when a favorite is toggled then a storage failure is thrown`() = runTest {
        // GIVEN
        val repository = createRepository()
        database?.close()

        // WHEN & THEN
        assertFailsWith<AppError.StorageFailure> { repository.toggle(testStation(id = "7"), FuelType.DIESEL_A) }
    }
}
