package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.testing.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RefuelDaoTest {
    private var database: AppDatabase? = null

    @AfterTest
    fun closeDatabase() {
        database?.close()
    }

    private fun kotlinx.coroutines.test.TestScope.dao(): RefuelDao {
        val created = createInMemoryDatabase(UnconfinedTestDispatcher(testScheduler))
        database = created
        return created.refuelDao()
    }

    private fun entity(id: String, dateMs: Long) = RefuelEntity(
        id = id,
        dateMs = dateMs,
        fuel = FuelType.DIESEL_A,
        liters = 40.0,
        pricePerLiter = 1.5,
        odometerKm = 12_000,
        full = true,
        station = "Repsol"
    )

    @Test
    fun `given refuels inserted in any order when observed then the most recent comes first`() = runTest {
        // GIVEN
        val dao = dao()
        dao.insert(entity("old", dateMs = 1_000))
        dao.insert(entity("new", dateMs = 3_000))
        dao.insert(entity("middle", dateMs = 2_000))

        // WHEN
        val ids = dao.observeAll().first().map { it.id }

        // THEN
        assertEquals(listOf("new", "middle", "old"), ids)
    }

    @Test
    fun `given a refuel when it is deleted by id then the others stay`() = runTest {
        // GIVEN
        val dao = dao()
        dao.insert(entity("a", dateMs = 1_000))
        dao.insert(entity("b", dateMs = 2_000))

        // WHEN
        dao.delete("a")

        // THEN
        assertEquals(listOf("b"), dao.observeAll().first().map { it.id })
    }

    @Test
    fun `given a stored refuel when it is read back then every field survives the round trip`() = runTest {
        // GIVEN
        val dao = dao()
        val original = entity("a", dateMs = 1_000).copy(odometerKm = null, full = false, station = null)

        // WHEN
        dao.insert(original)

        // THEN
        assertEquals(listOf(original), dao.observeAll().first())
    }
}
