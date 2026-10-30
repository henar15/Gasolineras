package com.example.gasolineras.features.favorites.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.favorites_alert_description
import com.example.gasolineras.resources.favorites_empty_title
import com.example.gasolineras.resources.favorites_explore
import com.example.gasolineras.resources.favorites_remove_description
import com.example.gasolineras.resources.favorites_title
import com.example.gasolineras.testing.aFavorite
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.testStation
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class FavoritesScreenUiTest {

    private val events = mutableListOf<FavoritesEvent>()
    private var backs = 0
    private val opened = mutableListOf<String>()

    private fun ComposeUiTest.mount(state: FavoritesUiState, alertsAvailable: Boolean = true) =
        setAppContent {
            FavoritesScreenContent(
                state = state,
                alertsAvailable = alertsAvailable,
                snackbar = SnackbarHostState(),
                onEvent = { events += it },
                onAlertSave = {},
                onStationClick = { opened += it },
                onBack = { backs++ }
            )
        }

    @Test
    fun `given the list is still being read when it is empty then the no favorites state is not shown`() =
        runComposeUiTest {
            // GIVEN
            mount(FavoritesUiState(listLoaded = false))
            val title = getString(Res.string.favorites_title)
            val empty = getString(Res.string.favorites_empty_title)

            // WHEN the texts are loaded
            waitForTexts(title)

            // THEN
            onNodeWithText(empty).assertDoesNotExist()
        }

    @Test
    fun `given the list was read and is empty when the screen is shown then it offers to explore`() =
        runComposeUiTest {
            // GIVEN
            mount(FavoritesUiState(listLoaded = true))
            val empty = getString(Res.string.favorites_empty_title)
            val explore = getString(Res.string.favorites_explore)
            waitForTexts(empty, explore)

            // WHEN
            onNodeWithText(explore).performClick()

            // THEN
            onNodeWithText(empty).assertIsDisplayed()
            assertEquals(1, backs)
        }

    @Test
    fun `given a favorite when it is removed then the remove event carries its id`() = runComposeUiTest {
        // GIVEN
        val favorite = aFavorite(id = "42", name = "REPSOL")
        mount(FavoritesUiState(favorites = listOf(favorite), listLoaded = true))
        val remove = getString(Res.string.favorites_remove_description, favorite.name)
        waitForTexts(getString(Res.string.favorites_title))

        // WHEN
        onNodeWithContentDescription(remove).performClick()

        // THEN
        assertEquals(listOf<FavoritesEvent>(FavoritesEvent.FavoriteRemoved("42")), events)
    }

    @Test
    fun `given a favorite when its row is tapped then its station opens`() = runComposeUiTest {
        // GIVEN
        val favorite = aFavorite(id = "42", name = "REPSOL")
        mount(
            FavoritesUiState(
                favorites = listOf(favorite),
                stations = mapOf("42" to testStation(id = "42", brandLabel = "REPSOL")),
                listLoaded = true
            )
        )
        waitForTexts(getString(Res.string.favorites_title))

        // WHEN
        onNodeWithText("REPSOL").performClick()

        // THEN
        assertEquals(listOf("42"), opened)
    }

    @Test
    fun `given alerts are not available on the device when favorites are listed then there is no alert button`() =
        runComposeUiTest {
            // GIVEN
            val favorite = aFavorite(name = "REPSOL")
            mount(FavoritesUiState(favorites = listOf(favorite), listLoaded = true), alertsAvailable = false)
            val alert = getString(Res.string.favorites_alert_description, favorite.name)
            waitForTexts(getString(Res.string.favorites_title))

            // WHEN / THEN
            onNodeWithContentDescription(alert).assertDoesNotExist()
        }
}
