package com.example.gasolineras.features.lpg.ui

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.features.lpg.domain.LpgAnalysis
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.keepHot
import com.example.gasolineras.testing.testStation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LpgViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private val madrid = GeoCoordinate(40.4168, -3.7038)

    private val gasoline = testStation("gas", prices = mapOf(FuelType.GASOLINE_95_E5 to 1.6))
    private val lpg = testStation("lpg", prices = mapOf(FuelType.LPG to 0.8))
    private val stations = FakeStationRepository(StationListing("", listOf(gasoline, lpg)))
    private val refuels = FakeRefuelsRepository()
    private val location = LocationRepositoryImpl()

    private fun profile(vehicle: Vehicle) = VehicleProfile(
        id = "a", name = "Car", type = VehicleType.CAR, vehicle = vehicle, search = SearchPreferences(FuelType.GASOLINE_95_E5)
    )

    private val profiles = FakeProfilesRepository(
        Profiles(listOf(profile(Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_95_E5))), activeId = "a")
    )

    private fun TestScope.createViewModel(): LpgViewModel =
        LpgViewModel(stations, profiles, refuels, location).also {
            keepHot(it.uiState)
            it.onEvent(LpgEvent.ScreenOpened)
        }

    @Test
    fun `given no position when the view model is created then nothing is downloaded`() = runTest(main.testDispatcher) {
        // WHEN
        val viewModel = createViewModel()

        // THEN
        assertFalse(viewModel.uiState.value.hasPosition)
        assertNull(viewModel.uiState.value.analysis)
        assertTrue(stations.requestedAreas.isEmpty())
    }

    @Test
    fun `given a car without LPG when the view model is created then the state says it is not bifuel`() =
        runTest(main.testDispatcher) {
            // GIVEN
            profiles.refresh(profile(Vehicle(bifuelLpg = false)))

            // WHEN
            val viewModel = createViewModel()

            // THEN
            assertFalse(viewModel.uiState.value.vehicle.bifuelLpg)
        }

    @Test
    fun `given a position when it arrives then the provinces of the radius are downloaded and compared`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()

            // WHEN
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))

            // THEN
            val state = viewModel.uiState.value
            assertTrue(state.hasPosition)
            assertFalse(state.loading)
            assertEquals(1, stations.requestedAreas.size)
            assertIs<LoadArea.Provinces>(stations.requestedAreas.single())
            assertIs<LpgAnalysis.Ready>(state.analysis)
        }

    @Test
    fun `given the same position again when it arrives then nothing is downloaded twice`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))

            // WHEN
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))

            // THEN
            assertEquals(1, stations.requestedAreas.size)
        }

    @Test
    fun `given a new radius when it is selected then the prices are downloaded again with it`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))

            // WHEN
            viewModel.onEvent(LpgEvent.RadiusSelected(50))

            // THEN
            assertEquals(50, viewModel.uiState.value.radiusKm)
            assertEquals(2, stations.requestedAreas.size)
        }

    @Test
    fun `given the download fails when the position arrives then the state keeps the error and retry downloads again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            stations.failure = AppError.NetworkUnavailable()
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))
            assertEquals(AppError.NetworkUnavailable(), viewModel.uiState.value.error)
            stations.failure = null

            // WHEN
            viewModel.onEvent(LpgEvent.RetryClicked)

            // THEN
            assertNull(viewModel.uiState.value.error)
            assertIs<LpgAnalysis.Ready>(viewModel.uiState.value.analysis)
        }

    @Test
    fun `given a trip length and the real consumption switch when the events arrive then the state follows`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))

            // WHEN
            viewModel.onEvent(LpgEvent.TripKmChanged(400))
            viewModel.onEvent(LpgEvent.UseRealConsumptionChanged(false))

            // THEN
            assertEquals(400, viewModel.uiState.value.tripKm)
            assertFalse(viewModel.uiState.value.useRealConsumption)
        }

    @Test
    fun `given the active car changes its base fuel when the state is read then the options follow it`() =
        runTest(main.testDispatcher) {
            // GIVEN: the car runs on gasoline and there is no 98 station around
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(madrid.lat, madrid.lon))
            assertIs<LpgAnalysis.Ready>(viewModel.uiState.value.analysis)

            // WHEN
            profiles.refresh(profile(Vehicle(bifuelLpg = true, baseFuel = FuelType.GASOLINE_98_E5)))

            // THEN
            assertEquals(LpgAnalysis.NoStations(lpgMissing = false), viewModel.uiState.value.analysis)
        }
}
