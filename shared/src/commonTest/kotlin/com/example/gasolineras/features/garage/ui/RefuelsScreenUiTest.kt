package com.example.gasolineras.features.garage.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.features.garage.domain.RefuelDraft
import com.example.gasolineras.features.garage.domain.refuelStats
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.error_storage
import com.example.gasolineras.resources.garage_refuels_first
import com.example.gasolineras.resources.refuels_add
import com.example.gasolineras.resources.refuels_delete_description
import com.example.gasolineras.resources.refuels_empty_title
import com.example.gasolineras.resources.refuels_new_title
import com.example.gasolineras.resources.refuels_title
import com.example.gasolineras.testing.aRefuel
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.waitForDescriptions
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class RefuelsScreenUiTest {

    private val events = mutableListOf<RefuelsEvent>()

    private fun stateOf(
        refuels: List<Refuel> = emptyList(),
        loading: Boolean = false,
        draft: RefuelDraft? = null,
        error: AppError? = null
    ) = RefuelsUiState(
        refuels = refuels,
        stats = refuelStats(refuels),
        fuelOptions = listOf(FuelType.GASOLINE_95_E5, FuelType.DIESEL_A),
        lastOdometerKm = refuels.firstOrNull()?.odometerKm,
        draft = draft,
        loading = loading,
        error = error
    )

    private fun ComposeUiTest.mount(state: RefuelsUiState) =
        setAppContent { RefuelsScreenContent(state = state, onEvent = { events += it }, onBack = {}) }

    @Test
    fun `given the refuels are still being read when the list is empty then the empty state is not shown`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf(loading = true))
            waitForTexts(getString(Res.string.refuels_title))

            // WHEN / THEN
            onNodeWithText(getString(Res.string.refuels_empty_title)).assertDoesNotExist()
        }

    @Test
    fun `given no refuels were logged when the screen is shown then its own button adds the first one`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf())
            val first = getString(Res.string.garage_refuels_first)
            waitForTexts(getString(Res.string.refuels_empty_title), first)

            // WHEN
            onNodeWithText(first).performClick()

            // THEN the floating button stays away: the empty state is the only action
            assertEquals(listOf<RefuelsEvent>(RefuelsEvent.NewRefuelOpened), events)
            onNodeWithContentDescription(getString(Res.string.refuels_add)).assertDoesNotExist()
        }

    @Test
    fun `given a logged refuel when the add button is tapped then the new refuel sheet is requested`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf(refuels = listOf(aRefuel())))
            val add = getString(Res.string.refuels_add)
            waitForDescriptions(add)

            // WHEN
            onNodeWithContentDescription(add).performClick()

            // THEN
            assertEquals(listOf<RefuelsEvent>(RefuelsEvent.NewRefuelOpened), events)
        }

    @Test
    fun `given a logged refuel when it is deleted then the delete event carries its id`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(refuels = listOf(aRefuel(id = "r7"))))
        val delete = getString(Res.string.refuels_delete_description)
        waitForDescriptions(delete)

        // WHEN
        onNodeWithContentDescription(delete).performClick()

        // THEN
        assertEquals(listOf<RefuelsEvent>(RefuelsEvent.RefuelDeleted("r7")), events)
    }

    @Test
    fun `given a draft when the screen is shown then the new refuel sheet is open`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(draft = RefuelDraft(fuel = FuelType.GASOLINE_95_E5)))

        // WHEN / THEN
        waitForTexts(getString(Res.string.refuels_new_title))
    }

    @Test
    fun `given a failed write when the screen is shown then the error is announced`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(error = AppError.StorageFailure()))
        val message = getString(Res.string.error_storage)

        // WHEN / THEN
        waitForTexts(message)
        onNodeWithText(message).assertIsDisplayed()
    }
}
