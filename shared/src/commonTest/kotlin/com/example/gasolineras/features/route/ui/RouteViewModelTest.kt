package com.example.gasolineras.features.route.ui

import com.example.gasolineras.core.data.LocationRepositoryImpl
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.LocationResult
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.RoutePlanner
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.FakeRoutePlanner
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.keepHot
import com.example.gasolineras.testing.testStation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private val start = GeoCoordinate(40.0, -3.7)
    private val end = GeoCoordinate(40.5, -3.7)
    private val destination = Place("Destino", "Madrid", end)
    private val route = ComputedRoute(listOf(start, GeoCoordinate(40.25, -3.7), end), km = 55.0, minutes = 40.0)

    private val gasoline = testStation(
        "gas", latitude = 40.2, longitude = -3.7, prices = mapOf(FuelType.GASOLINE_95_E5 to 1.5)
    )
    private val diesel = testStation("diesel", latitude = 40.3, longitude = -3.7, prices = mapOf(FuelType.DIESEL_A to 1.4))

    private val stations = FakeStationRepository(StationListing("", listOf(gasoline, diesel)))
    private val planner = FakeRoutePlanner(places = listOf(destination), route = route)
    private val location = LocationRepositoryImpl()
    private val profiles = FakeProfilesRepository(
        Profiles(
            listOf(
                VehicleProfile("a", "Car", VehicleType.CAR, Vehicle(tankLiters = 60), SearchPreferences(FuelType.DIESEL_A))
            ),
            activeId = "a"
        )
    )

    private fun TestScope.createViewModel(
        fuel: FuelType = FuelType.GASOLINE_95_E5,
        profiles: FakeProfilesRepository = this@RouteViewModelTest.profiles,
        refuels: FakeRefuelsRepository = FakeRefuelsRepository()
    ): RouteViewModel =
        RouteViewModel(stations, planner, profiles, refuels, location, fuel, main.testDispatcher)
            .also { keepHot(it.uiState) }

    @Test
    fun `given the initial fuel when the view model is created then the state starts with it and the active car`() =
        runTest(main.testDispatcher) {
            // WHEN
            val state = createViewModel(FuelType.DIESEL_A).uiState.value

            // THEN
            assertEquals(FuelType.DIESEL_A, state.fuel)
            assertEquals(60, state.vehicle.tankLiters)
            assertEquals(Endpoint.DESTINATION, state.editing)
            assertNull(state.route)
        }

    @Test
    fun `given a bifuel with two full LPG refuels when the view model is created then the car uses the measured LPG`() =
        runTest(main.testDispatcher) {
            // GIVEN: 32 L of LPG over 400 km = 8 L/100 km
            val bifuel = Vehicle(bifuelLpg = true, lpgConsumptionL100 = 7.5)
            val profiles = FakeProfilesRepository(
                Profiles(
                    listOf(VehicleProfile("a", "Car", VehicleType.CAR, bifuel, SearchPreferences(FuelType.LPG))),
                    activeId = "a"
                )
            )
            val refuels = FakeRefuelsRepository(listOf(lpgRefuel(10_400, 32.0), lpgRefuel(10_000, 30.0)))

            // WHEN
            val state = createViewModel(FuelType.LPG, profiles, refuels).uiState.value

            // THEN
            assertEquals(bifuel.copy(lpgConsumptionL100 = 8.0), state.vehicle)
        }

    private fun lpgRefuel(km: Int, liters: Double) = Refuel(
        id = km.toString(), dateMs = km.toLong(), fuel = FuelType.LPG, liters = liters, pricePerLiter = 0.9,
        odometerKm = km, full = true
    )

    @Test
    fun `given a location when it arrives then the state keeps the position`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel()

        // WHEN
        location.onResult(LocationResult.Ok(start.lat, start.lon))

        // THEN
        assertEquals(start, viewModel.uiState.value.userPosition)
    }

    @Test
    fun `given a short text when it is typed then no search is made`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel()

        // WHEN
        viewModel.onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "To"))
        advanceTimeBy(1_000)

        // THEN
        assertEquals("To", viewModel.uiState.value.destinationText)
        assertTrue(viewModel.uiState.value.suggestions.isEmpty())
    }

    @Test
    fun `given a text of three letters when the wait passes then the suggestions arrive`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()

            // WHEN
            viewModel.onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "Tol"))
            advanceTimeBy(1_000)

            // THEN
            assertEquals(listOf(destination), viewModel.uiState.value.suggestions)
            assertFalse(viewModel.uiState.value.searching)
        }

    @Test
    fun `given the search fails when the wait passes then the error is kept and nothing is suggested`() =
        runTest(main.testDispatcher) {
            // GIVEN
            planner.failure = AppError.NetworkUnavailable()
            val viewModel = createViewModel()

            // WHEN
            viewModel.onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "Tol"))
            advanceTimeBy(1_000)

            // THEN
            val state = viewModel.uiState.value
            assertEquals(AppError.NetworkUnavailable(), state.searchError)
            assertTrue(state.suggestions.isEmpty())
            assertFalse(state.searching)
        }

    @Test
    fun `given a failed search when retry is clicked then the same text is searched again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            planner.failure = AppError.NetworkUnavailable()
            val viewModel = createViewModel()
            viewModel.onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "Tol"))
            advanceTimeBy(1_000)
            planner.failure = null

            // WHEN
            viewModel.onEvent(RouteEvent.SearchRetryClicked)
            advanceTimeBy(1_000)

            // THEN
            val state = viewModel.uiState.value
            assertNull(state.searchError)
            assertEquals(listOf(destination), state.suggestions)
        }

    @Test
    fun `given a failed search when more text is typed then the error is cleared`() = runTest(main.testDispatcher) {
        // GIVEN
        planner.failure = AppError.NetworkUnavailable()
        val viewModel = createViewModel()
        viewModel.onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "Tol"))
        advanceTimeBy(1_000)

        // WHEN
        viewModel.onEvent(RouteEvent.TextChanged(Endpoint.DESTINATION, "To"))

        // THEN
        assertNull(viewModel.uiState.value.searchError)
    }

    @Test
    fun `given a destination and a known position when it is picked then the route and its stations are computed`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(start.lat, start.lon))

            // WHEN
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination))

            // THEN
            val state = viewModel.uiState.first { it.route != null && it.stations.isNotEmpty() }
            assertEquals(route, state.route)
            assertEquals(listOf("gas"), state.stations.map { it.station.id })
            assertEquals("Destino", state.destinationText)
            assertNull(state.editing)
            assertFalse(state.computing)
        }

    @Test
    fun `given no origin and no position when the destination is picked then the origin is reported unknown`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()

            // WHEN
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination))

            // THEN
            assertEquals(AppError.OriginUnknown(), viewModel.uiState.value.error)
        }

    @Test
    fun `given the route fails when computing then the error is kept and retry computes again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            planner.failure = AppError.NetworkUnavailable()
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(start.lat, start.lon))
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination))
            val failed = viewModel.uiState.first { it.error != null }
            assertEquals(AppError.NetworkUnavailable(), failed.error)
            assertFalse(failed.computing)
            planner.failure = null

            // WHEN
            viewModel.onEvent(RouteEvent.RetryClicked)

            // THEN
            val state = viewModel.uiState.first { it.route != null && it.stations.isNotEmpty() }
            assertNull(state.error)
        }

    @Test
    fun `given a computed route when the fuel changes then the stations of the new fuel are listed`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(start.lat, start.lon))
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination))
            viewModel.uiState.first { it.stations.isNotEmpty() }

            // WHEN
            viewModel.onEvent(RouteEvent.FuelSelected(FuelType.DIESEL_A))

            // THEN
            val state = viewModel.uiState.first { it.fuel == FuelType.DIESEL_A && it.stations.any { s -> s.station.id == "diesel" } }
            assertEquals(listOf("diesel"), state.stations.map { it.station.id })
        }

    @Test
    fun `given a picked origin when it is cleared then the route starts from the position again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.ORIGIN, Place("Origen", "", start)))
            assertEquals("Origen", viewModel.uiState.value.originText)

            // WHEN
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.ORIGIN, null))

            // THEN
            assertNull(viewModel.uiState.value.origin)
            assertEquals("", viewModel.uiState.value.originText)
        }

    @Test
    fun `given a detour when it is selected then the state keeps it`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel()

        // WHEN
        viewModel.onEvent(RouteEvent.DetourSelected(5.0))

        // THEN
        assertEquals(5.0, viewModel.uiState.value.detourKm)
    }

    @Test
    fun `given the destination field when it is focused then it becomes the one being edited without suggestions`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()

            // WHEN
            viewModel.onEvent(RouteEvent.EditStarted(Endpoint.ORIGIN))

            // THEN
            assertEquals(Endpoint.ORIGIN, viewModel.uiState.value.editing)
        }

    @Test
    fun `given a computed route when fuel changes then derived stop range and stretches are updated`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            location.onResult(LocationResult.Ok(start.lat, start.lon))
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination))
            val gasState = viewModel.uiState.first { it.stations.isNotEmpty() }
            assertEquals("gas", gasState.bestStop?.station?.id)
            assertTrue(gasState.stretches.isNotEmpty())
            assertTrue(gasState.range != null)

            // WHEN
            viewModel.onEvent(RouteEvent.FuelSelected(FuelType.DIESEL_A))
            val dieselState = viewModel.uiState.first {
                it.fuel == FuelType.DIESEL_A && it.bestStop?.station?.id == "diesel"
            }

            // THEN
            assertEquals("diesel", dieselState.bestStop?.station?.id)
            assertTrue(dieselState.stretches.isNotEmpty())
            assertTrue(dieselState.range != null)
        }

    @Test
    fun `given a route computation superseded by another when the first is cancelled then computing stays true`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val secondGate = CompletableDeferred<Unit>()
            var calls = 0
            val routeA = ComputedRoute(listOf(start, end), km = 55.0, minutes = 40.0)
            val routeB = ComputedRoute(listOf(start, GeoCoordinate(40.25, -3.7), end), km = 70.0, minutes = 55.0)
            val gatedPlanner = object : RoutePlanner {
                override suspend fun searchPlaces(text: String, near: GeoCoordinate?) = listOf(destination)
                override suspend fun route(origin: GeoCoordinate, destination: GeoCoordinate): ComputedRoute {
                    calls += 1
                    return if (calls == 1) {
                        CompletableDeferred<Unit>().await()
                        routeA
                    } else {
                        secondGate.await()
                        routeB
                    }
                }
            }
            val viewModel = RouteViewModel(
                stations, gatedPlanner, profiles, FakeRefuelsRepository(),
                location, FuelType.GASOLINE_95_E5, main.testDispatcher
            ).also { keepHot(it.uiState) }
            location.onResult(LocationResult.Ok(start.lat, start.lon))

            // WHEN
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination))
            runCurrent()
            viewModel.onEvent(RouteEvent.PlacePicked(Endpoint.DESTINATION, destination.copy(name = "Otro")))
            runCurrent()

            // THEN: superseded job must not clear computing while second job awaits
            assertTrue(viewModel.uiState.value.computing)

            secondGate.complete(Unit)
            val settled = viewModel.uiState.first { !it.computing && it.route == routeB }
            assertEquals(routeB, settled.route)
            assertFalse(settled.computing)
        }
}
