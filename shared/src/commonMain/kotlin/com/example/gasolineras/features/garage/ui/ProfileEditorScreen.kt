package com.example.gasolineras.features.garage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.platform.HandleBack
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.Haptics
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.ErrorSnackbarEffect
import com.example.gasolineras.core.ui.components.FuelRow
import com.example.gasolineras.core.ui.components.FuelToggle
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.features.garage.domain.refuelFuelOptions
import com.example.gasolineras.features.garage.ui.components.BifuelSection
import com.example.gasolineras.features.garage.ui.components.DeleteProfileDialog
import com.example.gasolineras.features.garage.ui.components.DeleteProfileSection
import com.example.gasolineras.features.garage.ui.components.DiscardChangesDialog
import com.example.gasolineras.features.garage.ui.components.FormSection
import com.example.gasolineras.features.garage.ui.components.ProfileNameField
import com.example.gasolineras.features.garage.ui.components.SearchDefaultsSection
import com.example.gasolineras.features.garage.ui.components.VehicleSection
import com.example.gasolineras.features.garage.ui.components.VehicleTypeSection
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_save
import com.example.gasolineras.resources.editor_fuel_title
import com.example.gasolineras.resources.editor_title_edit
import com.example.gasolineras.resources.editor_title_new
import org.jetbrains.compose.resources.stringResource

/**
 * Edits a car (the profile and what Explore starts with) or creates one. Nothing is saved until "Save" is tapped;
 * leaving with changes asks for confirmation. The screen leaves by itself when the editor has finished.
 */
@Composable
fun ProfileEditorScreen(viewModel: ProfileEditorViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onEvent(ProfileEditorEvent.ScreenOpened) }
    HandleBack(active = state.hasChanges) { viewModel.onEvent(ProfileEditorEvent.BackClicked) }
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(state.finished) {
        if (state.finished) currentOnBack()
    }
    ProfileEditorScreenContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
internal fun ProfileEditorScreenContent(
    state: ProfileEditorUiState,
    onEvent: (ProfileEditorEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbarEffect(state.error, snackbar) { onEvent(ProfileEditorEvent.ErrorDismissed) }
    ToolScreen(
        title = stringResource(if (state.isNew) Res.string.editor_title_new else Res.string.editor_title_edit),
        onBack = { onEvent(ProfileEditorEvent.BackClicked) },
        actions = {
            TextButton(
                enabled = state.validName && !state.loading && !state.saving,
                onClick = {
                    haptics.confirm()
                    onEvent(ProfileEditorEvent.SaveClicked)
                }
            ) { Text(stringResource(Res.string.action_save)) }
        },
        snackbarHost = { SnackbarHost(snackbar, Modifier.aboveNotices()) }
    ) { padding ->
        // Until the car is read there is nothing to edit.
        if (state.loading) return@ToolScreen
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.section)
        ) {
            ProfileForm(state, onEvent, haptics)
            if (!state.isNew) {
                DeleteProfileSection(
                    canDelete = state.canDelete,
                    onDelete = { onEvent(ProfileEditorEvent.DeleteClicked) }
                )
            }
        }
    }
    ProfileEditorDialogs(state, onEvent, haptics)
}

@Composable
private fun ProfileForm(state: ProfileEditorUiState, onEvent: (ProfileEditorEvent) -> Unit, haptics: Haptics) {
    val draft = state.draft
    ProfileNameField(
        name = draft.name,
        valid = state.validName,
        onChange = { onEvent(ProfileEditorEvent.NameChanged(it)) }
    )
    VehicleTypeSection(
        selected = draft.type,
        onSelect = { type ->
            if (type != draft.type) {
                haptics.selection()
                onEvent(ProfileEditorEvent.TypeSelected(type))
            }
        }
    )
    FormSection(stringResource(Res.string.editor_fuel_title)) {
        val onFuel: (FuelType) -> Unit = {
            haptics.selection()
            onEvent(ProfileEditorEvent.FuelSelected(it))
        }
        // A bifuel is driven on LPG or on its gasoline: those are the only ones Explore can open with.
        if (draft.vehicle.bifuelLpg) {
            FuelToggle(refuelFuelOptions(draft.vehicle), selectedItem = draft.search.fuel, onChange = onFuel)
        } else {
            FuelRow(selectedItem = draft.search.fuel, overMap = false, onChange = onFuel)
        }
    }
    val onVehicle: (Vehicle) -> Unit = { fresh ->
        if (fresh != draft.vehicle) haptics.step()
        onEvent(ProfileEditorEvent.VehicleChanged(fresh))
    }
    VehicleSection(vehicle = draft.vehicle, onChange = onVehicle)
    BifuelSection(vehicle = draft.vehicle, onChange = onVehicle)
    SearchDefaultsSection(
        search = draft.search,
        onSortOrder = {
            if (it != draft.search.sortOrder) {
                haptics.selection()
                onEvent(ProfileEditorEvent.SortOrderSelected(it))
            }
        },
        onRadius = {
            if (it != draft.search.radiusKm) {
                haptics.selection()
                onEvent(ProfileEditorEvent.RadiusSelected(it))
            }
        }
    )
}

@Composable
private fun ProfileEditorDialogs(state: ProfileEditorUiState, onEvent: (ProfileEditorEvent) -> Unit, haptics: Haptics) {
    if (state.confirmDiscard) {
        DiscardChangesDialog(
            onDiscard = { onEvent(ProfileEditorEvent.DiscardConfirmed) },
            onKeepEditing = { onEvent(ProfileEditorEvent.DiscardDismissed) }
        )
    }
    if (state.confirmDelete) {
        DeleteProfileDialog(
            profileName = state.savedName,
            onDelete = {
                haptics.confirm()
                onEvent(ProfileEditorEvent.DeleteConfirmed)
            },
            onCancel = { onEvent(ProfileEditorEvent.DeleteDismissed) }
        )
    }
}
