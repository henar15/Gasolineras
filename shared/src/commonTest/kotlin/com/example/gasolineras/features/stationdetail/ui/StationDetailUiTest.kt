package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_retry
import com.example.gasolineras.resources.detail_close
import com.example.gasolineras.resources.detail_favorite
import com.example.gasolineras.resources.detail_trend_error
import com.example.gasolineras.resources.fuel_diesel_a
import com.example.gasolineras.resources.fuel_gasoline_95_e5
import com.example.gasolineras.testing.setAppContentWithKoin
import com.example.gasolineras.testing.testStation
import com.example.gasolineras.testing.waitForDescriptions
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class StationDetailUiTest {

    private val allEvents = mutableListOf<StationDetailEvent>()

    /** The events the user caused: the cheapest-day section also announces itself when it scrolls into view. */
    private val events: List<StationDetailEvent> get() = allEvents.filterNot { it is StationDetailEvent.BestDayShown }
    private var backs = 0

    private val station = testStation(
        id = "1",
        brandLabel = "REPSOL",
        prices = mapOf(FuelType.GASOLINE_95_E5 to 1.599, FuelType.DIESEL_A to 1.749)
    )

    private fun ComposeUiTest.mount(state: StationDetailUiState) = setAppContentWithKoin {
        StationDetailContent(
            state = state,
            onEvent = { allEvents += it },
            onStationClick = {},
            onBack = { backs++ }
        )
    }

    @Test
    fun `given a station that is not a favorite when its switch is tapped then the toggle event is sent`() =
        runComposeUiTest {
            // GIVEN
            mount(StationDetailUiState(station = station, isFavorite = false))
            val favorite = getString(Res.string.detail_favorite)
            waitForDescriptions(favorite)
            onNodeWithContentDescription(favorite).assertIsOff()

            // WHEN
            onNodeWithContentDescription(favorite).performClick()

            // THEN
            assertEquals(listOf<StationDetailEvent>(StationDetailEvent.FavoriteToggled), events)
        }

    @Test
    fun `given a favorite station when the detail is shown then its switch is on`() = runComposeUiTest {
        // GIVEN
        mount(StationDetailUiState(station = station, isFavorite = true))
        val favorite = getString(Res.string.detail_favorite)
        waitForDescriptions(favorite)

        // WHEN / THEN
        onNodeWithContentDescription(favorite).assertIsOn()
    }

    @Test
    fun `given the price table when another fuel is tapped then it is selected and the current one stays marked`() =
        runComposeUiTest {
            // GIVEN
            mount(StationDetailUiState(station = station, fuel = FuelType.GASOLINE_95_E5))
            val gasoline = getString(Res.string.fuel_gasoline_95_e5)
            val diesel = getString(Res.string.fuel_diesel_a)
            waitForTexts(diesel)

            // WHEN
            onNode(hasText(diesel) and isSelectable()).performScrollTo().performClick()

            // THEN
            onNode(hasText(gasoline) and isSelectable()).assertIsSelected()
            onNode(hasText(diesel) and isSelectable()).assertIsNotSelected()
            assertEquals(listOf<StationDetailEvent>(StationDetailEvent.FuelSelected(FuelType.DIESEL_A)), events)
        }

    @Test
    fun `given the history failed to load when retry is tapped then the trend is requested again`() =
        runComposeUiTest {
            // GIVEN
            mount(StationDetailUiState(station = station, trend = TrendState.Error))
            val retry = getString(Res.string.action_retry)
            waitForTexts(getString(Res.string.detail_trend_error), retry)

            // WHEN
            onNodeWithText(retry).performScrollTo().performClick()

            // THEN
            assertEquals(listOf<StationDetailEvent>(StationDetailEvent.TrendRetried), events)
        }

    @Test
    fun `given the detail with a close action when it is tapped then it goes back`() = runComposeUiTest {
        // GIVEN
        mount(StationDetailUiState(station = station))
        val close = getString(Res.string.detail_close)
        waitForDescriptions(close)

        // WHEN
        onNodeWithContentDescription(close).performClick()

        // THEN
        assertEquals(1, backs)
    }
}
