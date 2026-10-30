package com.example.gasolineras.features.explore.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.filters_clear
import com.example.gasolineras.resources.filters_only_24h
import com.example.gasolineras.resources.filters_radius_help
import com.example.gasolineras.resources.filters_view_results
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class FiltersSheetUiTest {

    private val only24hChanges = mutableListOf<Boolean>()
    private val brandToggles = mutableListOf<String>()
    private var clears = 0
    private var closes = 0

    private fun ComposeUiTest.mount(
        filters: Filters = Filters(),
        brands: List<String> = emptyList(),
        positionKnown: Boolean = true
    ) = setAppContent {
        FiltersSheet(
            filters = filters,
            availableBrands = brands,
            positionKnown = positionKnown,
            onRadiusChange = {},
            onMaxPriceChange = {},
            onOnly24hChange = { only24hChanges += it },
            onBrandToggle = { brandToggles += it },
            onClear = { clears++ },
            onClose = { closes++ }
        )
    }

    @Test
    fun `given the 24 hours filter is off when it is tapped then it is reported as switched on`() = runComposeUiTest {
        // GIVEN
        mount(Filters(only24h = false))
        val only24h = getString(Res.string.filters_only_24h)
        waitForTexts(only24h)
        onNodeWithText(only24h).assertIsOff()

        // WHEN
        onNodeWithText(only24h).performClick()

        // THEN
        assertEquals(listOf(true), only24hChanges)
    }

    @Test
    fun `given the 24 hours filter is on when the sheet is shown then the switch is on`() = runComposeUiTest {
        // GIVEN
        mount(Filters(only24h = true))
        val only24h = getString(Res.string.filters_only_24h)
        waitForTexts(only24h)

        // WHEN / THEN
        onNodeWithText(only24h).assertIsOn()
    }

    @Test
    fun `given selected brands when the sheet is shown then only those chips are selected and a tap toggles one`() =
        runComposeUiTest {
            // GIVEN
            mount(Filters(brands = setOf("BP")), brands = listOf("REPSOL", "BP"))
            waitForTexts("REPSOL", "BP")

            // WHEN
            onNodeWithText("REPSOL").performClick()

            // THEN
            onNodeWithText("BP").assertIsSelected()
            onNodeWithText("REPSOL").assertIsNotSelected()
            assertEquals(listOf("REPSOL"), brandToggles)
        }

    @Test
    fun `given the sheet when clear and view results are tapped then each callback runs once`() = runComposeUiTest {
        // GIVEN
        mount()
        val clear = getString(Res.string.filters_clear)
        val view = getString(Res.string.filters_view_results)
        waitForTexts(clear, view)

        // WHEN
        onNodeWithText(clear).performClick()
        onNodeWithText(view).performClick()

        // THEN
        assertEquals(1, clears)
        assertEquals(1, closes)
    }

    @Test
    fun `given the position is unknown when the sheet is shown then the radius explains what it needs`() =
        runComposeUiTest {
            // GIVEN
            mount(positionKnown = false)
            val help = getString(Res.string.filters_radius_help)

            // WHEN / THEN
            waitForTexts(help)
        }

    @Test
    fun `given the position is known when the sheet is shown then the radius needs no explanation`() = runComposeUiTest {
        // GIVEN
        mount(positionKnown = true)
        val help = getString(Res.string.filters_radius_help)
        val clear = getString(Res.string.filters_clear)

        // WHEN the sheet is fully loaded
        waitForTexts(clear)

        // THEN
        onNodeWithText(help).assertDoesNotExist()
    }
}
