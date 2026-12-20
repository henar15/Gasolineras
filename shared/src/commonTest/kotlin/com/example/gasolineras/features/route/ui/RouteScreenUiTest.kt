package com.example.gasolineras.features.route.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.utils.GeoCoordinate
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.error_network_unavailable
import com.example.gasolineras.resources.error_route_not_found
import com.example.gasolineras.resources.fuel_diesel_a
import com.example.gasolineras.resources.route_best_name
import com.example.gasolineras.resources.route_best_title
import com.example.gasolineras.resources.route_computing
import com.example.gasolineras.resources.route_empty_title
import com.example.gasolineras.resources.route_retry
import com.example.gasolineras.resources.route_station_with_locality
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.testStation
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class RouteScreenUiTest {

    private val events = mutableListOf<RouteEvent>()
    private val opened = mutableListOf<String>()

    private fun ComposeUiTest.mount(state: RouteUiState) = setAppContent {
        RouteScreenContent(
            state = state,
            onEvent = { events += it },
            onStationClick = { opened += it },
            onBack = {},
            showMap = false
        )
    }

    private val route = ComputedRoute(
        points = listOf(GeoCoordinate(40.0, -3.7), GeoCoordinate(40.4, -3.7)),
        km = 55.0,
        minutes = 40.0
    )

    @Test
    fun `given no route yet when the screen is shown then it invites to plan one`() = runComposeUiTest {
        // GIVEN
        mount(RouteUiState())

        // WHEN / THEN
        waitForTexts(getString(Res.string.route_empty_title))
    }

    @Test
    fun `given the route is being computed when the screen is shown then it says so`() = runComposeUiTest {
        // GIVEN
        mount(RouteUiState(computing = true))

        // WHEN / THEN
        waitForTexts(getString(Res.string.route_computing))
    }

    @Test
    fun `given the route failed when retry is tapped then the retry event is sent`() = runComposeUiTest {
        // GIVEN
        mount(RouteUiState(error = AppError.RouteNotFound()))
        val retry = getString(Res.string.route_retry)
        waitForTexts(getString(Res.string.error_route_not_found), retry)

        // WHEN
        onNodeWithText(retry).performClick()

        // THEN
        assertEquals(listOf<RouteEvent>(RouteEvent.RetryClicked), events)
    }

    @Test
    fun `given the place search failed when retry is tapped then the search is retried`() = runComposeUiTest {
        // GIVEN
        mount(RouteUiState(searchError = AppError.NetworkUnavailable()))
        val retry = getString(Res.string.route_retry)
        waitForTexts(getString(Res.string.error_network_unavailable), retry)

        // WHEN
        onNodeWithText(retry).performClick()

        // THEN
        assertEquals(listOf<RouteEvent>(RouteEvent.SearchRetryClicked), events)
    }

    @Test
    fun `given stations along a route when it is shown then the best stop leads and opens its station`() =
        runComposeUiTest {
            // GIVEN
            val station = testStation(id = "s1", brandLabel = "REPSOL", prices = mapOf(FuelType.GASOLINE_95_E5 to 1.5))
            mount(
                RouteUiState(
                    route = route,
                    editing = null,
                    stations = listOf(RouteStation(station, price = 1.5, routeKm = 10.0, detourKm = 0.5))
                ).withDerived()
            )
            val name = getString(
                Res.string.route_best_name,
                getString(Res.string.route_station_with_locality, "REPSOL", "Madrid"),
                10
            )
            waitForTexts(getString(Res.string.route_best_title), name)

            // WHEN
            onNodeWithText(name).performClick()

            // THEN
            onNodeWithText(getString(Res.string.route_best_title)).assertIsDisplayed()
            assertEquals(listOf("s1"), opened)
        }

    @Test
    fun `given the fuel chips when another fuel is tapped then that fuel is selected`() = runComposeUiTest {
        // GIVEN
        mount(RouteUiState())
        val diesel = getString(Res.string.fuel_diesel_a)
        waitForTexts(diesel)

        // WHEN
        onNodeWithText(diesel).performClick()

        // THEN
        assertEquals(listOf<RouteEvent>(RouteEvent.FuelSelected(FuelType.DIESEL_A)), events)
    }
}
