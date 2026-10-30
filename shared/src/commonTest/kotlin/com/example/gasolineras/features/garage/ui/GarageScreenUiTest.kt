package com.example.gasolineras.features.garage.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.features.garage.domain.GarageSummary
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_back
import com.example.gasolineras.resources.garage_add_car
import com.example.gasolineras.resources.garage_edit_description
import com.example.gasolineras.resources.garage_profiles_title
import com.example.gasolineras.resources.garage_refuels_first
import com.example.gasolineras.resources.garage_refuels_title
import com.example.gasolineras.resources.garage_title
import com.example.gasolineras.testing.aProfile
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.waitForDescriptions
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class GarageScreenUiTest {

    private val events = mutableListOf<GarageEvent>()
    private val edited = mutableListOf<String?>()
    private var refuelsOpened = 0
    private var backs = 0

    private val profiles = Profiles(
        items = listOf(aProfile(id = "a", name = "Furgo"), aProfile(id = "b", name = "Moto", type = VehicleType.MOTORCYCLE)),
        activeId = "a"
    )

    private fun stateOf(profiles: Profiles? = this.profiles, refuelCount: Int = 0) = GarageUiState(
        profiles = profiles,
        refuelCount = refuelCount,
        summary = GarageSummary(
            drivingRangeKm = 600,
            lastMonth = null,
            consumption = null,
            consumptionWithLpg = false,
            costPer100Km = null
        )
    )

    private fun ComposeUiTest.mount(state: GarageUiState, withBack: Boolean = true) = setAppContent {
        GarageScreenContent(
            state = state,
            onEvent = { events += it },
            onEdit = { edited += it },
            onViewRefuels = { refuelsOpened++ },
            onBack = if (withBack) ({ backs++ }) else null
        )
    }

    @Test
    fun `given the cars are not read yet when the screen is shown then only its title is`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(profiles = null))
        waitForTexts(getString(Res.string.garage_title))

        // WHEN / THEN
        onNodeWithText(getString(Res.string.garage_profiles_title)).assertDoesNotExist()
    }

    @Test
    fun `given two cars when the screen is shown then the active one is selected and the other can be chosen`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf())
            waitForTexts("Moto")

            // WHEN
            onNodeWithText("Moto").performScrollTo().performClick()

            // THEN
            onNode(hasText("Furgo") and isSelectable()).assertIsSelected()
            onNode(hasText("Moto") and isSelectable()).assertIsNotSelected()
            assertEquals(listOf<GarageEvent>(GarageEvent.ProfileChosen("b")), events)
        }

    @Test
    fun `given the cars card when add and edit are tapped then the editor opens for a new and for that car`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf())
            val add = getString(Res.string.garage_add_car)
            val editMoto = getString(Res.string.garage_edit_description, "Moto")
            waitForTexts(add)

            // WHEN
            onNodeWithText(add).performScrollTo().performClick()
            onNodeWithContentDescription(editMoto).performScrollTo().performClick()

            // THEN
            assertEquals(listOf(null, "b"), edited)
        }

    @Test
    fun `given no refuels when the first refuel button is tapped then the refuels screen opens`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(refuelCount = 0))
        val first = getString(Res.string.garage_refuels_first)
        waitForTexts(first)

        // WHEN
        onNodeWithText(first).performScrollTo().performClick()

        // THEN
        assertEquals(1, refuelsOpened)
    }

    @Test
    fun `given logged refuels when the refuels card is tapped then the refuels screen opens`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(refuelCount = 3))
        val title = getString(Res.string.garage_refuels_title)
        waitForTexts(title)

        // WHEN
        onNodeWithText(title).performScrollTo().performClick()

        // THEN
        assertEquals(1, refuelsOpened)
    }

    @Test
    fun `given the garage shown as a screen when back is tapped then it goes back`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(), withBack = true)
        val back = getString(Res.string.action_back)
        waitForDescriptions(back)

        // WHEN
        onNodeWithContentDescription(back).performClick()

        // THEN
        assertEquals(1, backs)
    }

    @Test
    fun `given the garage shown as a destination when it is displayed then it has its heading and no back button`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf(), withBack = false)
            val title = getString(Res.string.garage_title)
            waitForTexts(title)

            // WHEN / THEN
            onNodeWithText(title).assertIsDisplayed()
            onNodeWithContentDescription(getString(Res.string.action_back)).assertDoesNotExist()
        }
}
