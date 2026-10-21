package com.example.gasolineras.features.favorites.ui

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.testing.FakeFavoritesRepository
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.testStation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class FavoritesViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private fun favorite(id: String, province: String = "05", threshold: Double? = null) = Favorite(
        id = id, name = "Station $id", locality = "Avila", provinceId = province, fuel = FuelType.GASOLINE_95_E5,
        threshold = threshold
    )

    private fun station(id: String, price: Double): Station =
        testStation(id = id, prices = mapOf(FuelType.GASOLINE_95_E5 to price))

    private class Fixture(
        val favorites: FakeFavoritesRepository,
        val stations: FakeStationRepository,
        val viewModel: FavoritesViewModel
    )

    private fun createFixture(
        favorites: List<Favorite> = emptyList(),
        listing: StationListing = StationListing("", emptyList())
    ): Fixture {
        val favoritesRepository = FakeFavoritesRepository(favorites)
        val stationRepository = FakeStationRepository(listing)
        return Fixture(favoritesRepository, stationRepository, FavoritesViewModel(stationRepository, favoritesRepository))
    }

    @Test
    fun `given favorites when the screen opens then their provinces are loaded and prices shown by id`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(
                favorites = listOf(favorite("1", "05"), favorite("2", "28")),
                listing = StationListing("d", listOf(station("1", 1.5), station("2", 1.6), station("3", 1.7)))
            )

            fixture.viewModel.onEvent(FavoritesEvent.ScreenOpened)

            val state = fixture.viewModel.uiState.first { it.stations.isNotEmpty() }
            assertEquals(setOf("1", "2"), state.stations.keys)
            assertEquals(listOf<LoadArea>(LoadArea.Provinces(setOf("05", "28"))), fixture.stations.requestedAreas)
        }

    @Test
    fun `given no favorites when the screen opens then nothing is downloaded`() = runTest(main.testDispatcher) {
        val fixture = createFixture()

        fixture.viewModel.onEvent(FavoritesEvent.ScreenOpened)

        assertEquals(emptyList(), fixture.stations.requestedAreas)
        assertEquals(false, fixture.viewModel.uiState.value.loading)
    }

    @Test
    fun `given a failing download when the screen opens then the error is kept and loading ends`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(favorites = listOf(favorite("1")))
            fixture.stations.failure = AppError.NetworkUnavailable()

            fixture.viewModel.onEvent(FavoritesEvent.ScreenOpened)

            val state = fixture.viewModel.uiState.first { it.error != null }
            assertIs<AppError.NetworkUnavailable>(state.error)
            assertEquals(false, state.loading)
        }

    @Test
    fun `given a favorite when it is removed then it leaves the list`() = runTest(main.testDispatcher) {
        val fixture = createFixture(favorites = listOf(favorite("1"), favorite("2")))

        fixture.viewModel.onEvent(FavoritesEvent.FavoriteRemoved("1"))

        assertEquals(listOf("2"), fixture.viewModel.uiState.first { it.favorites.size == 1 }.favorites.map { it.id })
    }

    @Test
    fun `given a threshold when the alert is saved then the favorite is updated and re-armed`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(favorites = listOf(favorite("1").copy(notified = true)))

            fixture.viewModel.onEvent(FavoritesEvent.AlertSaved(favorite("1", threshold = 1.4).copy(notified = true)))

            val saved = fixture.viewModel.uiState.first { it.favorites.single().threshold != null }.favorites.single()
            assertEquals(1.4, saved.threshold)
            assertEquals(false, saved.notified)
        }

    @Test
    fun `given the alert is cleared when it is saved then the threshold is gone`() = runTest(main.testDispatcher) {
        val fixture = createFixture(favorites = listOf(favorite("1", threshold = 1.4)))

        fixture.viewModel.onEvent(FavoritesEvent.AlertSaved(favorite("1", threshold = null)))

        assertNull(fixture.viewModel.uiState.first { true }.favorites.single().threshold)
    }

    @Test
    fun `given the list was not read yet when the state is first observed then it is not loaded`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(favorites = listOf(favorite("1")))

            assertEquals(false, fixture.viewModel.uiState.value.listLoaded)
            assertEquals(true, fixture.viewModel.uiState.first { it.listLoaded }.listLoaded)
        }

    @Test
    fun `given a failing database when a favorite is removed then the error is shown and it stays`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(favorites = listOf(favorite("1")))
            fixture.favorites.failure = AppError.StorageFailure()

            fixture.viewModel.onEvent(FavoritesEvent.FavoriteRemoved("1"))

            assertIs<AppError.StorageFailure>(fixture.viewModel.uiState.first { it.writeError != null }.writeError)
            assertEquals(listOf("1"), fixture.favorites.current.map { it.id })
        }

    @Test
    fun `given a failing database when an alert is saved then the error is shown and the old alert stays`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(favorites = listOf(favorite("1")))
            fixture.favorites.failure = AppError.StorageFailure()

            fixture.viewModel.onEvent(FavoritesEvent.AlertSaved(favorite("1", threshold = 1.4)))

            assertIs<AppError.StorageFailure>(fixture.viewModel.uiState.first { it.writeError != null }.writeError)
            assertNull(fixture.favorites.current.single().threshold)
        }

    @Test
    fun `given a write error was shown when it is dismissed then the state forgets it`() =
        runTest(main.testDispatcher) {
            val fixture = createFixture(favorites = listOf(favorite("1")))
            fixture.favorites.failure = AppError.StorageFailure()
            fixture.viewModel.onEvent(FavoritesEvent.FavoriteRemoved("1"))
            fixture.viewModel.uiState.first { it.writeError != null }

            fixture.viewModel.onEvent(FavoritesEvent.ErrorDismissed)

            assertNull(fixture.viewModel.uiState.first { it.writeError == null }.writeError)
        }
}
