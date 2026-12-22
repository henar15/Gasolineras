package com.example.gasolineras.features.stationdetail.ui

import com.example.gasolineras.core.data.ExplorationRepositoryImpl
import com.example.gasolineras.core.domain.ExplorationSnapshot
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.StationListing
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.features.stationdetail.domain.LpgVersusBase
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeFavoritesRepository
import com.example.gasolineras.testing.FakeHistoryRepository
import com.example.gasolineras.testing.FakeStationRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import com.example.gasolineras.testing.keepHot
import com.example.gasolineras.testing.testStation
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber

class StationDetailViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() = main.setUp()

    @AfterTest
    fun tearDown() = main.tearDown()

    private val gasolinePrices = mapOf(FuelType.GASOLINE_95_E5 to 1.70, FuelType.DIESEL_A to 1.60)
    private val target = testStation("target", prices = gasolinePrices)
    private val others = listOf(1.50, 1.60, 1.80).mapIndexed { i, price ->
        testStation("o$i", prices = mapOf(FuelType.GASOLINE_95_E5 to price))
    }
    private val bifuelStation = testStation(
        "bifuel", prices = mapOf(FuelType.GASOLINE_95_E5 to 1.70, FuelType.LPG to 0.90)
    )
    private val repository = FakeStationRepository(StationListing("", listOf(target, bifuelStation) + others))
    private val exploration = ExplorationRepositoryImpl()
    private val history = FakeHistoryRepository()
    private val favorites = FakeFavoritesRepository()
    private val clock = FakeClock(nowMs = 1_790_000_000_000L)

    private fun items(vararg stations: com.example.gasolineras.core.domain.Station) =
        stations.map { StationItem(it, it.prices.getValue(FuelType.GASOLINE_95_E5), distanceKm = 1.0) }

    private fun publishExploration(
        fuel: FuelType = FuelType.GASOLINE_95_E5,
        vehicle: Vehicle = Vehicle(tankLiters = 40)
    ) = exploration.publish(
        ExplorationSnapshot(
            fuel = fuel,
            vehicle = vehicle,
            date = "19/10/2026",
            results = items(target, *others.toTypedArray()),
            stations = listOf(target) + others
        )
    )

    private fun TestScope.createViewModel(
        id: String = "target",
        initialFuel: FuelType? = null
    ): StationDetailViewModel = StationDetailViewModel(
        id, initialFuel, repository, exploration, history, favorites, clock, main.testDispatcher
    ).also {
            keepHot(it.uiState)
            it.onEvent(StationDetailEvent.ScreenOpened)
        }

    @Test
    fun `given a known station when the detail opens then the station and the explored fuel are shown`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()

            // WHEN
            val state = createViewModel().uiState.value

            // THEN
            assertEquals("target", state.station?.id)
            assertEquals(FuelType.GASOLINE_95_E5, state.fuel)
            assertEquals(40, state.fillLiters)
        }

    @Test
    fun `given an unknown station when the detail opens then there is no station`() = runTest(main.testDispatcher) {
        assertNull(createViewModel("missing").uiState.value.station)
    }

    @Test
    fun `given the explored fuel is not sold there when the detail opens then the first fuel it sells is used`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration(fuel = FuelType.GASOLINE_98_E5)

            // WHEN
            val state = createViewModel().uiState.value

            // THEN
            assertEquals(FuelType.GASOLINE_95_E5, state.fuel)
        }

    @Test
    fun `given the loaded stations when the detail opens then the station is compared with those of its province`() =
        runTest(main.testDispatcher) {
            // GIVEN: 1.50 1.60 1.70 1.80 and the station sells at 1.70
            publishExploration()

            // WHEN
            val comparison = createViewModel().uiState.value.comparison

            // THEN
            assertEquals(3, comparison.rank)
            assertEquals(4, comparison.total)
            assertEquals("o0", comparison.cheapest?.station?.id)
        }

    @Test
    fun `given the station among the nearby results when the detail opens then it says where it stands nearby`() =
        runTest(main.testDispatcher) {
            // GIVEN: nearby 1.50 1.60 1.70 1.80 and the station sells at 1.70
            publishExploration()

            // WHEN
            val nearby = createViewModel().uiState.value.nearby

            // THEN
            assertEquals(3, nearby?.rank)
            assertEquals(4, nearby?.total)
        }

    @Test
    fun `given another fuel chosen in the detail when it shows then there is no nearby position`() =
        runTest(main.testDispatcher) {
            publishExploration()
            val viewModel = createViewModel()

            viewModel.onEvent(StationDetailEvent.FuelSelected(FuelType.DIESEL_A))

            assertNull(viewModel.uiState.value.nearby)
        }

    @Test
    fun `given a filtered list when the detail opens then the comparison ignores the filters`() =
        runTest(main.testDispatcher) {
            // GIVEN: the explored list was filtered down to the station alone, but four stations are loaded
            exploration.publish(
                ExplorationSnapshot(
                    fuel = FuelType.GASOLINE_95_E5, vehicle = Vehicle(tankLiters = 40), date = "d",
                    results = items(target),
                    stations = listOf(target) + others
                )
            )

            // WHEN
            val comparison = createViewModel().uiState.value.comparison

            // THEN
            assertEquals(3, comparison.rank)
            assertEquals(4, comparison.total)
        }

    @Test
    fun `given two stations tied at the lowest price when the detail opens then it never says it costs 0 less`() =
        runTest(main.testDispatcher) {
            // GIVEN: the station and another one both at the lowest price
            val tied = testStation("tied", prices = mapOf(FuelType.GASOLINE_95_E5 to 1.70))
            exploration.publish(
                ExplorationSnapshot(
                    fuel = FuelType.GASOLINE_95_E5, vehicle = Vehicle(tankLiters = 40), date = "d",
                    stations = listOf(tied, target)
                )
            )

            // WHEN
            val comparison = createViewModel().uiState.value.comparison

            // THEN
            assertEquals(1, comparison.rank)
            assertEquals("target", comparison.cheapest?.station?.id)
        }

    @Test
    fun `given another fuel when it is selected then the station is ranked among those that sell it`() =
        runTest(main.testDispatcher) {
            // GIVEN: three more stations sell diesel, so the province average exists
            val extra = listOf(1.40, 1.40, 1.40).mapIndexed { i, p -> testStation("d$i", prices = mapOf(FuelType.DIESEL_A to p)) }
            exploration.publish(
                ExplorationSnapshot(
                    fuel = FuelType.GASOLINE_95_E5, vehicle = Vehicle(tankLiters = 40), date = "d",
                    results = items(target, *others.toTypedArray()),
                    stations = listOf(target) + others + extra
                )
            )
            val vm = createViewModel()

            // WHEN
            vm.onEvent(StationDetailEvent.FuelSelected(FuelType.DIESEL_A))

            // THEN
            val state = vm.uiState.value
            assertEquals(FuelType.DIESEL_A, state.fuel)
            assertEquals(4, state.comparison.rank)
            assertEquals(PriceLevel.EXPENSIVE, state.comparison.level)
            assertNotNull(state.averages[FuelType.DIESEL_A])
        }

    @Test
    fun `given the province average of the explored fuel when there are too few stations then the published one is used`() =
        runTest(main.testDispatcher) {
            // GIVEN
            exploration.publish(
                ExplorationSnapshot(
                    fuel = FuelType.GASOLINE_95_E5, date = "d", results = items(target),
                    provincialAverages = mapOf(target.provinceId to ProvincialAverage(1.65, 8)),
                    stations = listOf(target)
                )
            )

            // WHEN
            val averages = createViewModel().uiState.value.averages

            // THEN
            assertEquals(ProvincialAverage(1.65, 8), averages[FuelType.GASOLINE_95_E5])
        }

    @Test
    fun `given the detail is opened when the history arrives then the trend has the points and the current price`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()

            // WHEN
            val trend = createViewModel().uiState.value.trend

            // THEN
            val data = assertIs<TrendState.Data>(trend)
            assertEquals(1.70, data.points.last().price)
            assertTrue(data.points.size > 2)
        }

    @Test
    fun `given the history fails when the detail opens then the trend is an error and retry loads it again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            history.failure = AppError.NetworkUnavailable()
            publishExploration()
            val vm = createViewModel()
            assertIs<TrendState.Error>(vm.uiState.value.trend)
            history.failure = null

            // WHEN
            vm.onEvent(StationDetailEvent.TrendRetried)

            // THEN
            assertIs<TrendState.Data>(vm.uiState.value.trend)
        }

    @Test
    fun `given the section is not seen when the detail opens then the best day is not requested`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()
            val vm = createViewModel()
            val afterTrend = history.requests

            // THEN
            assertEquals(BestDayState.Initial, vm.uiState.value.bestDay)
            assertEquals(afterTrend, history.requests)
        }

    @Test
    fun `given the best day section is seen when the history arrives then the cheapest weekday is computed`() =
        runTest(main.testDispatcher) {
            // GIVEN: Mondays are 2 cents cheaper
            history.priceOn = { date -> if (date.dayOfWeek == DayOfWeek.MONDAY) 1.48 else 1.50 }
            publishExploration()
            val vm = createViewModel()

            // WHEN
            vm.onEvent(StationDetailEvent.BestDayShown)

            // THEN
            val data = assertIs<BestDayState.Data>(vm.uiState.value.bestDay)
            assertEquals(DayOfWeek.MONDAY, data.byDay.minByOrNull { it.value }?.key)
            assertEquals(1, DayOfWeek.MONDAY.isoDayNumber)
        }

    @Test
    fun `given the best day fails when it is seen then it is an error and retry loads it again`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()
            val vm = createViewModel()
            history.failure = AppError.NetworkUnavailable()
            vm.onEvent(StationDetailEvent.BestDayShown)
            assertIs<BestDayState.Error>(vm.uiState.value.bestDay)
            history.failure = null

            // WHEN
            vm.onEvent(StationDetailEvent.BestDayRetried)

            // THEN
            assertIs<BestDayState.Data>(vm.uiState.value.bestDay)
        }

    @Test
    fun `given a station when the favorite is toggled then it becomes a favorite and back`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()
            val vm = createViewModel()
            assertFalse(vm.uiState.value.isFavorite)

            // WHEN
            vm.onEvent(StationDetailEvent.FavoriteToggled)

            // THEN
            assertTrue(vm.uiState.value.isFavorite)
            vm.onEvent(StationDetailEvent.FavoriteToggled)
            assertFalse(vm.uiState.value.isFavorite)
        }

    @Test
    fun `given a failing database when the favorite is toggled then it is not a favorite and the error is shown`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()
            val vm = createViewModel()
            favorites.failure = AppError.StorageFailure()

            // WHEN
            vm.onEvent(StationDetailEvent.FavoriteToggled)

            // THEN
            assertFalse(vm.uiState.value.isFavorite)
            assertIs<AppError.StorageFailure>(vm.uiState.value.error)
        }

    @Test
    fun `given an error was shown when it is dismissed then the state forgets it`() = runTest(main.testDispatcher) {
        // GIVEN
        publishExploration()
        val vm = createViewModel()
        favorites.failure = AppError.StorageFailure()
        vm.onEvent(StationDetailEvent.FavoriteToggled)

        // WHEN
        vm.onEvent(StationDetailEvent.ErrorDismissed)

        // THEN
        assertNull(vm.uiState.value.error)
    }

    private val bifuelCar = Vehicle(tankLiters = 50, bifuelLpg = true, lpgTankLiters = 40)

    @Test
    fun `given a bifuel car and the LPG fuel when the detail opens then the fill uses the usable LPG tank`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration(fuel = FuelType.LPG, vehicle = bifuelCar)

            // WHEN
            val state = createViewModel("bifuel").uiState.value

            // THEN
            assertEquals(FuelType.LPG, state.fuel)
            assertEquals(32, state.fillLiters)
        }

    @Test
    fun `given a bifuel car when the detail opens then it says how much cheaper LPG is than its gasoline here`() =
        runTest(main.testDispatcher) {
            // GIVEN: 0.90 against 1.70
            publishExploration(fuel = FuelType.LPG, vehicle = bifuelCar)

            // WHEN
            val state = createViewModel("bifuel").uiState.value

            // THEN
            assertEquals(LpgVersusBase(FuelType.GASOLINE_95_E5, cheaperBy = 0.8, percent = 47), state.lpgVersusBase)
        }

    @Test
    fun `given a car without LPG when the detail opens then there is no LPG comparison`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration(fuel = FuelType.LPG)

            // WHEN
            val state = createViewModel("bifuel").uiState.value

            // THEN
            assertNull(state.lpgVersusBase)
        }

    @Test
    fun `given a bifuel car on LPG when the gasoline chip is chosen then the fill is the whole tank`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration(fuel = FuelType.LPG, vehicle = bifuelCar)
            val vm = createViewModel("bifuel")

            // WHEN
            vm.onEvent(StationDetailEvent.FuelSelected(FuelType.GASOLINE_95_E5))

            // THEN
            assertEquals(50, vm.uiState.value.fillLiters)
        }

    @Test
    fun `given an initial fuel when the station sells it then the detail starts on it`() =
        runTest(main.testDispatcher) {
            // GIVEN: the exploration is on gasoline but the user comes from the LPG screen
            publishExploration(fuel = FuelType.GASOLINE_95_E5, vehicle = bifuelCar)

            // WHEN
            val state = createViewModel("bifuel", initialFuel = FuelType.LPG).uiState.value

            // THEN
            assertEquals(FuelType.LPG, state.fuel)
            assertEquals(32, state.fillLiters)
        }

    @Test
    fun `given an initial fuel when the station does not sell it then the detail starts on the explored one`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration(fuel = FuelType.GASOLINE_95_E5, vehicle = bifuelCar)

            // WHEN
            val state = createViewModel("target", initialFuel = FuelType.LPG).uiState.value

            // THEN
            assertEquals(FuelType.GASOLINE_95_E5, state.fuel)
        }

    @Test
    fun `given favorite and trend changes when toggled then derived comparison and averages remain unchanged`() =
        runTest(main.testDispatcher) {
            // GIVEN
            publishExploration()
            val vm = createViewModel()
            val initial = vm.uiState.value

            // WHEN
            vm.onEvent(StationDetailEvent.FavoriteToggled)
            vm.onEvent(StationDetailEvent.TrendRetried)
            val afterLocal = vm.uiState.value

            // THEN
            assertTrue(afterLocal.isFavorite)
            assertEquals(initial.averages, afterLocal.averages)
            assertEquals(initial.comparison, afterLocal.comparison)
            assertEquals(initial.nearby, afterLocal.nearby)

            // WHEN fuel changes
            vm.onEvent(StationDetailEvent.FuelSelected(FuelType.DIESEL_A))
            val afterFuel = vm.uiState.value

            // THEN
            assertEquals(FuelType.DIESEL_A, afterFuel.fuel)
            assertNull(afterFuel.nearby)
        }
}
