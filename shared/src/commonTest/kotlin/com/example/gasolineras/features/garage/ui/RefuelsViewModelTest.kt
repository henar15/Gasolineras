package com.example.gasolineras.features.garage.ui

import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.testing.FakeClock
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RefuelsViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private fun profile(vehicle: Vehicle = Vehicle()) = VehicleProfile(
        id = "a", name = "Car", type = VehicleType.CAR, vehicle = vehicle, search = SearchPreferences(FuelType.DIESEL_A)
    )

    private fun refuel(id: String, dateMs: Long, price: Double = 1.4, km: Int? = null) = Refuel(
        id = id, dateMs = dateMs, fuel = FuelType.DIESEL_A, liters = 30.0, pricePerLiter = price, odometerKm = km
    )

    private val clock = FakeClock(nowMs = 5_000L)
    private val refuels = FakeRefuelsRepository()
    private val profiles = FakeProfilesRepository(Profiles(listOf(profile()), activeId = "a"))

    private fun createViewModel() = RefuelsViewModel(refuels, profiles, clock, IdGenerator { "new-id" })

    @Test
    fun `given recorded refuels when the view model is created then the state lists them with their stats`() =
        runTest(main.testDispatcher) {
            // GIVEN
            refuels.add(refuel("1", dateMs = 10))
            refuels.add(refuel("2", dateMs = 20))

            // WHEN
            val state = createViewModel().uiState.first { it.refuels.isNotEmpty() }

            // THEN
            assertEquals(listOf("2", "1"), state.refuels.map { it.id })
            assertEquals(listOf(FuelType.DIESEL_A), state.stats.consumptions.map { it.fuel })
            assertNull(state.draft)
        }

    @Test
    fun `given the new refuel is requested when the event arrives then a draft with the last price is open`() =
        runTest(main.testDispatcher) {
            // GIVEN
            refuels.add(refuel("1", dateMs = 10, price = 1.459, km = 1200))
            val viewModel = createViewModel()

            // WHEN
            viewModel.onEvent(RefuelsEvent.NewRefuelOpened)

            // THEN
            val state = viewModel.uiState.first { it.draft != null }
            assertEquals("1,459", assertNotNull(state.draft).priceText)
            assertEquals(1200, state.lastOdometerKm)
        }

    @Test
    fun `given a bifuel car when the draft opens then the fuel options are LPG and its base fuel`() =
        runTest(main.testDispatcher) {
            // GIVEN
            profiles.create("Bifuel", VehicleType.CAR, Vehicle(bifuelLpg = true, baseFuel = FuelType.DIESEL_A), SearchPreferences(FuelType.DIESEL_A))
                .also(profiles::activate)

            // WHEN
            val state = createViewModel().uiState.first { it.fuelOptions.contains(FuelType.LPG) }

            // THEN
            assertEquals(listOf(FuelType.LPG, FuelType.DIESEL_A), state.fuelOptions)
        }

    @Test
    fun `given an open draft when the amount and price are typed then the liters follow`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            viewModel.onEvent(RefuelsEvent.NewRefuelOpened)
            viewModel.onEvent(RefuelsEvent.PriceChanged("1,5"))

            // WHEN
            viewModel.onEvent(RefuelsEvent.AmountChanged("30"))

            // THEN
            val draft = assertNotNull(viewModel.uiState.first { it.draft?.litersText == "20,00" }.draft)
            assertEquals("30", draft.amountText)
        }

    @Test
    fun `given a valid draft when it is saved then the refuel is recorded with the clock and id and the sheet closes`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            viewModel.onEvent(RefuelsEvent.NewRefuelOpened)
            viewModel.onEvent(RefuelsEvent.PriceChanged("1,5"))
            viewModel.onEvent(RefuelsEvent.LitersChanged("20"))
            viewModel.onEvent(RefuelsEvent.OdometerChanged("900"))

            // WHEN
            viewModel.onEvent(RefuelsEvent.NewRefuelSaved)

            // THEN
            val saved = refuels.items.value.single()
            assertEquals("new-id", saved.id)
            assertEquals(5_000L, saved.dateMs)
            assertEquals(900, saved.odometerKm)
            assertNull(viewModel.uiState.first { it.draft == null }.draft)
        }

    @Test
    fun `given an invalid draft when it is saved then nothing is recorded and the sheet stays open`() =
        runTest(main.testDispatcher) {
            // GIVEN
            val viewModel = createViewModel()
            viewModel.onEvent(RefuelsEvent.NewRefuelOpened)

            // WHEN
            viewModel.onEvent(RefuelsEvent.NewRefuelSaved)

            // THEN
            assertEquals(emptyList(), refuels.items.value)
            assertNotNull(viewModel.uiState.first { it.draft != null }.draft)
        }

    @Test
    fun `given an open draft when it is dismissed then it disappears`() = runTest(main.testDispatcher) {
        // GIVEN
        val viewModel = createViewModel()
        viewModel.onEvent(RefuelsEvent.NewRefuelOpened)

        // WHEN
        viewModel.onEvent(RefuelsEvent.NewRefuelDismissed)

        // THEN
        assertNull(viewModel.uiState.first { it.draft == null }.draft)
    }

    @Test
    fun `given a recorded refuel when it is deleted then it is gone`() = runTest(main.testDispatcher) {
        // GIVEN
        refuels.add(refuel("1", dateMs = 10))
        val viewModel = createViewModel()

        // WHEN
        viewModel.onEvent(RefuelsEvent.RefuelDeleted("1"))

        // THEN
        assertEquals(emptyList(), viewModel.uiState.first { it.refuels.isEmpty() }.refuels)
    }
}
