package com.example.gasolineras.features.garage.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_save
import com.example.gasolineras.resources.editor_delete_button
import com.example.gasolineras.resources.editor_delete_confirm
import com.example.gasolineras.resources.editor_delete_only_note
import com.example.gasolineras.resources.editor_delete_title
import com.example.gasolineras.resources.editor_discard_confirm
import com.example.gasolineras.resources.editor_discard_keep
import com.example.gasolineras.resources.editor_discard_title
import com.example.gasolineras.resources.editor_name_label
import com.example.gasolineras.resources.editor_name_required
import com.example.gasolineras.resources.editor_title_edit
import com.example.gasolineras.resources.editor_title_new
import com.example.gasolineras.testing.aProfile
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class ProfileEditorScreenUiTest {

    private val events = mutableListOf<ProfileEditorEvent>()

    private fun stateOf(
        draft: VehicleProfile = aProfile(),
        isNew: Boolean = false,
        canDelete: Boolean = true,
        confirmDiscard: Boolean = false,
        confirmDelete: Boolean = false,
        loading: Boolean = false,
        saving: Boolean = false
    ) = ProfileEditorUiState(
        draft = draft,
        isNew = isNew,
        savedName = draft.name,
        hasChanges = false,
        canDelete = canDelete,
        confirmDiscard = confirmDiscard,
        confirmDelete = confirmDelete,
        loading = loading,
        saving = saving
    )

    private fun ComposeUiTest.mount(state: ProfileEditorUiState) =
        setAppContent { ProfileEditorScreenContent(state = state, onEvent = { events += it }) }

    @Test
    fun `given a new car with no name when the editor is shown then it cannot be saved and says why`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf(draft = aProfile(name = ""), isNew = true, canDelete = false))
            val save = getString(Res.string.action_save)
            waitForTexts(getString(Res.string.editor_title_new), save)

            // WHEN / THEN
            onNodeWithText(save).assertIsNotEnabled()
            onNodeWithText(getString(Res.string.editor_name_required)).assertIsDisplayed()
        }

    @Test
    fun `given a new car with a name when save is tapped then the save event is sent`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(draft = aProfile(name = "Furgo"), isNew = true, canDelete = false))
        val save = getString(Res.string.action_save)
        waitForTexts(save)

        // WHEN
        onNodeWithText(save).assertIsEnabled().performClick()

        // THEN
        assertEquals(listOf<ProfileEditorEvent>(ProfileEditorEvent.SaveClicked), events)
    }

    @Test
    fun `given an existing car with no name of its own when the editor is shown then it can still be saved`() =
        runComposeUiTest {
            // GIVEN the stored name is blank: the car shows the default name of the language
            mount(stateOf(draft = aProfile(name = ""), isNew = false))
            val save = getString(Res.string.action_save)
            waitForTexts(getString(Res.string.editor_title_edit), save)

            // WHEN / THEN
            onNodeWithText(save).assertIsEnabled()
        }

    @Test
    fun `given a save in flight when the editor is shown then save is disabled`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(saving = true))
        val save = getString(Res.string.action_save)
        waitForTexts(save)

        // WHEN / THEN
        onNodeWithText(save).assertIsNotEnabled()
    }

    @Test
    fun `given the car is still being read when the editor is shown then the form is not`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(loading = true))
        waitForTexts(getString(Res.string.editor_title_edit))

        // WHEN / THEN
        onNodeWithText(getString(Res.string.editor_name_label)).assertDoesNotExist()
    }

    @Test
    fun `given one of several cars when delete is tapped then the delete event is sent`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(canDelete = true))
        val delete = getString(Res.string.editor_delete_button)
        waitForTexts(delete)

        // WHEN
        onNodeWithText(delete).performScrollTo().assertIsEnabled().performClick()

        // THEN
        assertEquals(listOf<ProfileEditorEvent>(ProfileEditorEvent.DeleteClicked), events)
    }

    @Test
    fun `given the only car when the editor is shown then delete is disabled and explained`() = runComposeUiTest {
        // GIVEN
        mount(stateOf(canDelete = false))
        val delete = getString(Res.string.editor_delete_button)
        waitForTexts(delete)

        // WHEN / THEN
        onNodeWithText(delete).performScrollTo().assertIsNotEnabled()
        onNodeWithText(getString(Res.string.editor_delete_only_note)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `given the discard question when keep editing and discard are tapped then each event is sent`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf(confirmDiscard = true))
            val keep = getString(Res.string.editor_discard_keep)
            val discard = getString(Res.string.editor_discard_confirm)
            waitForTexts(getString(Res.string.editor_discard_title), keep, discard)

            // WHEN
            onNodeWithText(keep).performClick()
            onNodeWithText(discard).performClick()

            // THEN
            assertEquals(
                listOf<ProfileEditorEvent>(ProfileEditorEvent.DiscardDismissed, ProfileEditorEvent.DiscardConfirmed),
                events
            )
        }

    @Test
    fun `given the delete question when it is confirmed then it names the car and sends the confirmation`() =
        runComposeUiTest {
            // GIVEN
            mount(stateOf(draft = aProfile(name = "Furgo"), confirmDelete = true))
            val title = getString(Res.string.editor_delete_title, "Furgo")
            val confirm = getString(Res.string.editor_delete_confirm)
            waitForTexts(title, confirm)

            // WHEN
            onNodeWithText(confirm).performClick()

            // THEN
            assertEquals(listOf<ProfileEditorEvent>(ProfileEditorEvent.DeleteConfirmed), events)
        }
}
