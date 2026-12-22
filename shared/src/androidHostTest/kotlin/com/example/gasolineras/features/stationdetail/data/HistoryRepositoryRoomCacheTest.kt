package com.example.gasolineras.features.stationdetail.data

import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.network.StationApi
import com.example.gasolineras.core.network.createHttpClient
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import com.example.gasolineras.testing.createInMemoryDatabase
import com.example.gasolineras.testing.testStation
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class HistoryRepositoryRoomCacheTest {

    private var database: AppDatabase? = null

    @AfterTest
    fun closeDatabase() {
        database?.close()
    }

    private fun TestScope.createDao(): HistoryDao {
        val created = createInMemoryDatabase(UnconfinedTestDispatcher(testScheduler))
        database = created
        return created.historyDao()
    }

    private fun apiResponding(status: HttpStatusCode, body: String, onRequest: () -> Unit = {}): StationApi {
        val engine = MockEngine { request ->
            assertEquals("energia.serviciosmin.gob.es", request.url.host)
            onRequest()
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        return StationApi(createHttpClient(engine))
    }

    private val okBody =
        """{"Fecha":"","ListaEESSPrecio":[{"IDEESS":"1001","PrecioProducto":"1,429"},""" +
            """{"IDEESS":"1002","PrecioProducto":"1,399"}]}"""

    private val today = LocalDate(2026, 12, 20)
    private val station1001 = testStation(id = "1001", municipalityId = "4354")
    private val station1002 = testStation(id = "1002", municipalityId = "4354")

    @Test
    fun `given cached history in room when a new repository faces a 503 outage then history and daily succeed`() =
        runTest {
            // GIVEN
            val dao = createDao()
            val warmRepo = HistoryRepositoryImpl(apiResponding(HttpStatusCode.OK, okBody), dao)
            val expectedHistory = warmRepo.history(station1001, FuelType.GASOLINE_95_E5, today, days = 6, step = 3)
            val expectedDaily = warmRepo.daily(station1001, FuelType.GASOLINE_95_E5, today, days = 3)
            var outageCalls = 0
            val outageRepo = HistoryRepositoryImpl(
                apiResponding(HttpStatusCode.ServiceUnavailable, "Service Unavailable") { outageCalls += 1 },
                dao
            )

            // WHEN
            val cachedHistory = outageRepo.history(station1001, FuelType.GASOLINE_95_E5, today, days = 6, step = 3)
            val cachedDaily = outageRepo.daily(station1001, FuelType.GASOLINE_95_E5, today, days = 3)

            // THEN
            assertEquals(expectedHistory, cachedHistory)
            assertEquals(expectedDaily, cachedDaily)
            assertEquals(0, outageCalls)
        }

    @Test
    fun `given another station in the same municipality when queried after restart then room serves its price`() =
        runTest {
            // GIVEN
            val dao = createDao()
            val warmRepo = HistoryRepositoryImpl(apiResponding(HttpStatusCode.OK, okBody), dao)
            warmRepo.history(station1001, FuelType.GASOLINE_95_E5, today, days = 3, step = 3)
            var outageCalls = 0
            val outageRepo = HistoryRepositoryImpl(
                apiResponding(HttpStatusCode.ServiceUnavailable, "Service Unavailable") { outageCalls += 1 },
                dao
            )

            // WHEN
            val points = outageRepo.history(station1002, FuelType.GASOLINE_95_E5, today, days = 3, step = 3)

            // THEN
            assertEquals(listOf(PricePoint(LocalDate(2026, 12, 17), 1.399)), points)
            assertEquals(0, outageCalls)
        }

    @Test
    fun `given entries older than retention window when history is fetched then stale rows are pruned`() = runTest {
        // GIVEN
        val dao = createDao()
        val productId = FuelType.GASOLINE_95_E5.productId
        dao.upsert(HistoryCacheEntity("4354", productId, "2026-01-01", """{"1001":1.5}"""))
        val repo = HistoryRepositoryImpl(apiResponding(HttpStatusCode.OK, okBody), dao)

        // WHEN
        repo.history(station1001, FuelType.GASOLINE_95_E5, today, days = 3, step = 3)

        // THEN
        assertTrue(dao.findSlices("4354", productId, listOf("2026-01-01")).isEmpty())
        assertEquals(1, dao.findSlices("4354", productId, listOf("2026-12-17")).size)
    }

    @Test
    fun `given a closed room database when history is fetched then it falls back to network without crashing`() =
        runTest {
            // GIVEN
            val dao = createDao()
            database?.close()
            database = null
            val repo = HistoryRepositoryImpl(apiResponding(HttpStatusCode.OK, okBody), dao)

            // WHEN
            val points = repo.history(station1001, FuelType.GASOLINE_95_E5, today, days = 3, step = 3)

            // THEN
            assertEquals(listOf(PricePoint(LocalDate(2026, 12, 17), 1.429)), points)
        }
}
