package com.example.gasolineras.features.explore.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.features.explore.ui.components.StationsSheetContent
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_retry
import com.example.gasolineras.resources.explore_clear_filters
import com.example.gasolineras.resources.explore_loading_location_title
import com.example.gasolineras.resources.explore_no_results_title
import com.example.gasolineras.resources.explore_view_all_spain
import com.example.gasolineras.resources.sheet_load_error
import com.example.gasolineras.resources.sort_best
import com.example.gasolineras.resources.sort_distance
import com.example.gasolineras.resources.sort_price
import com.example.gasolineras.testing.setAppContentWithKoin
import com.example.gasolineras.testing.testStation
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class StationsSheetUiTest {

    private val clicked = mutableListOf<String>()
    private val sorts = mutableListOf<SortOrder>()
    private var retries = 0
    private var viewAll = 0
    private var clears = 0

    private fun ComposeUiTest.mount(state: ExploreUiState) = setAppContentWithKoin {
        StationsSheetContent(
            state = state,
            selectedId = null,
            markedId = null,
            currentMinute = LocalDateTime(2026, 10, 30, 12, 0),
            onViewDetail = {},
            onDirections = { _, _, _ -> },
            onUnmark = {},
            onSortOrderChange = { sorts += it },
            onStationClick = { clicked += it },
            onViewAll = { viewAll++ },
            onClearFilters = { clears++ },
            onRetry = { retries++ },
            onNoLocationChip = {},
            onCardHeight = {},
            onSummaryHeight = {},
            navInset = 0.dp
        )
    }

    private fun item(id: String, brand: String, price: Double, km: Double? = null) =
        StationItem(
            station = testStation(id = id, brandLabel = brand, prices = mapOf(FuelType.GASOLINE_95_E5 to price)),
            price = price,
            distanceKm = km
        )

    @Test
    fun `given the first load is running when the sheet is shown then it says what it is waiting for`() =
        runComposeUiTest {
            // GIVEN
            mount(ExploreUiState(loading = true))

            // WHEN / THEN
            waitForTexts(getString(Res.string.explore_loading_location_title))
        }

    @Test
    fun `given the download failed with nothing cached when retry is tapped then it is retried`() = runComposeUiTest {
        // GIVEN
        mount(ExploreUiState(error = AppError.NetworkUnavailable(), date = ""))
        val retry = getString(Res.string.action_retry)
        waitForTexts(getString(Res.string.sheet_load_error), retry)

        // WHEN
        onNodeWithText(retry).performClick()

        // THEN
        assertEquals(1, retries)
    }

    @Test
    fun `given no results with a radius and filters when the buttons are tapped then each callback runs`() =
        runComposeUiTest {
            // GIVEN
            mount(ExploreUiState(date = "30/10/2026", activeFilters = 1))
            val all = getString(Res.string.explore_view_all_spain)
            val clear = getString(Res.string.explore_clear_filters)
            waitForTexts(getString(Res.string.explore_no_results_title), all, clear)

            // WHEN
            onNodeWithText(all).performClick()
            onNodeWithText(clear).performClick()

            // THEN
            assertEquals(1, viewAll)
            assertEquals(1, clears)
        }

    @Test
    fun `given results when a station row is tapped then its id is reported`() = runComposeUiTest {
        // GIVEN
        mount(
            ExploreUiState(
                date = "30/10/2026",
                results = listOf(item("1", "REPSOL", 1.50), item("2", "SHELL", 1.60))
            )
        )
        waitUntilAtLeastOneExists(hasContentDescription("SHELL", substring = true, ignoreCase = true), 15_000)

        // WHEN
        onNode(hasContentDescription("SHELL", substring = true, ignoreCase = true)).performClick()

        // THEN
        assertEquals(listOf("2"), clicked)
    }

    @Test
    fun `given no position when the sheet is shown then only the price order can be chosen`() = runComposeUiTest {
        // GIVEN
        mount(
            ExploreUiState(
                date = "30/10/2026",
                hasSearchPosition = false,
                results = listOf(item("1", "REPSOL", 1.50))
            )
        )
        val best = getString(Res.string.sort_best)
        val cheapest = getString(Res.string.sort_price)
        val nearest = getString(Res.string.sort_distance)
        waitForTexts(best, cheapest, nearest)

        // WHEN / THEN
        onNodeWithText(cheapest).assertIsEnabled()
        onNodeWithText(best).assertIsNotEnabled()
        onNodeWithText(nearest).assertIsNotEnabled()
    }

    @Test
    fun `given a position when another order is tapped then it is requested`() = runComposeUiTest {
        // GIVEN
        mount(
            ExploreUiState(
                date = "30/10/2026",
                hasSearchPosition = true,
                shownSortOrder = SortOrder.PRICE,
                results = listOf(item("1", "REPSOL", 1.50, km = 2.0))
            )
        )
        val nearest = getString(Res.string.sort_distance)
        waitForTexts(nearest)

        // WHEN
        onNodeWithText(nearest).performClick()

        // THEN
        assertEquals(listOf(SortOrder.DISTANCE), sorts)
    }
}
