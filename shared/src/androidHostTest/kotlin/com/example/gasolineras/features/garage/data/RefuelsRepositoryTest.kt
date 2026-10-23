package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.testing.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RefuelsRepositoryTest {
    private var database: AppDatabase? = null

    @AfterTest
    fun closeDatabase() {
        database?.close()
    }

    private fun TestScope.createRepository(): RefuelsRepositoryImpl {
        val created = createInMemoryDatabase(UnconfinedTestDispatcher(testScheduler))
        database = created
        return RefuelsRepositoryImpl(created.refuelDao(), ReadFailureMonitor())
    }

    private fun refuel(id: String, dateMs: Long) =
        Refuel(id, dateMs, FuelType.GASOLINE_95_E5, liters = 30.0, pricePerLiter = 1.6, odometerKm = 5_000)

    @Test
    fun `given refuels added when observed then they come back as domain objects most recent first`() = runTest {
        // GIVEN
        val repository = createRepository()
        val older = refuel("older", dateMs = 1_000)
        val newer = refuel("newer", dateMs = 2_000)

        // WHEN
        repository.add(older)
        repository.add(newer)

        // THEN
        assertEquals(listOf(newer, older), repository.items.first())
    }

    @Test
    fun `given a stored refuel when it is deleted then it disappears from the list`() = runTest {
        // GIVEN
        val repository = createRepository()
        repository.add(refuel("a", dateMs = 1_000))
        repository.add(refuel("b", dateMs = 2_000))

        // WHEN
        repository.delete("a")

        // THEN
        assertEquals(listOf("b"), repository.items.first().map { it.id })
    }

    @Test
    fun `given a closed database when adding a refuel then a storage failure is thrown`() = runTest {
        // GIVEN
        val repository = createRepository()
        database?.close()

        // WHEN & THEN
        assertFailsWith<AppError.StorageFailure> { repository.add(refuel("a", dateMs = 1_000)) }
    }
}
