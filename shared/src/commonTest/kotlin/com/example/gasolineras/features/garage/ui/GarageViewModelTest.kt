package com.example.gasolineras.features.garage.ui

import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.testing.FakeProfilesRepository
import com.example.gasolineras.testing.FakeRefuelsRepository
import com.example.gasolineras.testing.MainDispatcherHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GarageViewModelTest {

    private val main = MainDispatcherHelper()

    @BeforeTest
    fun setUp() {
        main.setUp()
    }

    @AfterTest
    fun tearDown() {
        main.tearDown()
    }

    private fun profile(id: String) = VehicleProfile(
        id = id, name = "Car $id", type = VehicleType.CAR, vehicle = Vehicle(), search = SearchPreferences(FuelType.DIESEL_A)
    )

    private fun refuel(id: Long) = Refuel(
        id = id.toString(), dateMs = id, fuel = FuelType.DIESEL_A, liters = 30.0, pricePerLiter = 1.5, odometerKm = null, full = true
    )

    private val profiles = FakeProfilesRepository(Profiles(listOf(profile("a"), profile("b")), activeId = "a"))
    private val refuels = FakeRefuelsRepository()

    @Test
    fun `given the stored profiles when the view model is created then the state has them and the active one`() =
        runTest(main.testDispatcher) {
            val viewModel = GarageViewModel(profiles, refuels)

            val state = viewModel.uiState.first { it.profiles.items.isNotEmpty() }

            assertEquals(listOf("a", "b"), state.profiles.items.map { it.id })
            assertEquals("a", state.profiles.active.id)
        }

    @Test
    fun `given another profile is chosen when the event arrives then it becomes the active one`() =
        runTest(main.testDispatcher) {
            val viewModel = GarageViewModel(profiles, refuels)

            viewModel.onEvent(GarageEvent.ProfileChosen("b"))

            assertEquals("b", viewModel.uiState.first { it.profiles.activeId == "b" }.profiles.active.id)
        }

    @Test
    fun `given the refuels change when a refuel is added then the summary follows`() = runTest(main.testDispatcher) {
        val viewModel = GarageViewModel(profiles, refuels)
        assertEquals(0, viewModel.uiState.first { true }.refuelCount)

        refuels.add(refuel(1))

        assertEquals(1, viewModel.uiState.first { it.refuelCount == 1 }.refuelCount)
    }

    @Test
    fun `given the refuels are still being read when the state is first observed then it is loading`() =
        runTest(main.testDispatcher) {
            val viewModel = GarageViewModel(profiles, refuels)

            assertEquals(true, viewModel.uiState.value.loading)
            assertEquals(false, viewModel.uiState.first { !it.loading }.loading)
        }
}
