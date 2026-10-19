package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.features.garage.domain.ProfilesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** What happens on the car editor. Once the editor has finished every event is ignored (a double tap does nothing). */
sealed interface ProfileEditorEvent {
    /** A change to a field of the draft. */
    sealed interface Edit : ProfileEditorEvent

    data class NameChanged(val text: String) : Edit

    data class TypeSelected(val type: VehicleType) : Edit

    data class FuelSelected(val fuel: FuelType) : Edit

    data class VehicleChanged(val vehicle: Vehicle) : Edit

    data class SortOrderSelected(val sortOrder: SortOrder) : Edit

    /** null = no distance limit. */
    data class RadiusSelected(val radiusKm: Int?) : Edit

    data object SaveClicked : ProfileEditorEvent

    data object BackClicked : ProfileEditorEvent

    data object DiscardConfirmed : ProfileEditorEvent

    data object DiscardDismissed : ProfileEditorEvent

    data object DeleteClicked : ProfileEditorEvent

    data object DeleteConfirmed : ProfileEditorEvent

    data object DeleteDismissed : ProfileEditorEvent
}

data class ProfileEditorUiState(
    /** What the user is editing; nothing reaches the repository until it is saved. */
    val draft: VehicleProfile,
    val isNew: Boolean,
    /** Name of the stored car (not the edited one), for the delete confirmation. */
    val savedName: String,
    val hasChanges: Boolean,
    /** False for a new car and for the only car (one must always remain). */
    val canDelete: Boolean,
    val confirmDiscard: Boolean = false,
    val confirmDelete: Boolean = false,
    /** The screen leaves when this is true. */
    val finished: Boolean = false
) {
    val validName: Boolean get() = draft.name.isNotBlank()
}

/**
 * Edits the car [profileId], or a new one when it is null. With [startBifuel] the draft starts as bifuel as a pending
 * change (nothing is saved until "Save").
 */
class ProfileEditorViewModel(
    private val profiles: ProfilesRepository,
    profileId: String?,
    startBifuel: Boolean
) : ViewModel() {

    private data class Local(
        val draft: VehicleProfile,
        val confirmDiscard: Boolean = false,
        val confirmDelete: Boolean = false,
        val finished: Boolean = false
    )

    private val original: VehicleProfile? =
        profileId?.let { id -> profiles.profiles.value.items.firstOrNull { it.id == id } }
    private val baseline: VehicleProfile = original ?: initialProfile(Vehicle(), "").copy(name = "")
    private val local = MutableStateFlow(
        Local(
            draft = if (startBifuel) baseline.copy(vehicle = baseline.vehicle.copy(bifuelLpg = true)) else baseline,
            // An id that no longer exists leaves at once.
            finished = profileId != null && original == null
        )
    )

    val uiState: StateFlow<ProfileEditorUiState> = combine(profiles.profiles, local) { current, edited ->
        state(current, edited)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        state(profiles.profiles.value, local.value)
    )

    fun onEvent(event: ProfileEditorEvent) {
        if (local.value.finished) return
        when (event) {
            is ProfileEditorEvent.Edit -> local.update { it.copy(draft = it.draft.edited(event)) }
            ProfileEditorEvent.SaveClicked -> save()
            ProfileEditorEvent.BackClicked -> back()
            ProfileEditorEvent.DiscardConfirmed -> local.update { it.copy(confirmDiscard = false, finished = true) }
            ProfileEditorEvent.DiscardDismissed -> local.update { it.copy(confirmDiscard = false) }
            ProfileEditorEvent.DeleteClicked -> requestDelete()
            ProfileEditorEvent.DeleteConfirmed -> delete()
            ProfileEditorEvent.DeleteDismissed -> local.update { it.copy(confirmDelete = false) }
        }
    }

    private fun VehicleProfile.edited(event: ProfileEditorEvent.Edit): VehicleProfile = when (event) {
        is ProfileEditorEvent.NameChanged -> copy(name = event.text.take(MAX_PROFILE_NAME_LENGTH))
        is ProfileEditorEvent.TypeSelected -> copy(type = event.type)
        is ProfileEditorEvent.FuelSelected -> copy(search = search.copy(fuel = event.fuel))
        is ProfileEditorEvent.VehicleChanged -> copy(vehicle = event.vehicle)
        is ProfileEditorEvent.SortOrderSelected -> copy(search = search.copy(sortOrder = event.sortOrder))
        is ProfileEditorEvent.RadiusSelected -> copy(search = search.copy(radiusKm = event.radiusKm))
    }

    private fun requestDelete() {
        val allowed = canDelete(profiles.profiles.value)
        local.update { it.copy(confirmDelete = allowed) }
    }

    private fun save() {
        val draft = local.value.draft
        if (draft.name.isBlank()) return
        val named = draft.copy(name = draft.name.trim())
        if (original == null) {
            profiles.activate(profiles.create(named.name, named.type, named.vehicle, named.search))
        } else {
            profiles.refresh(named)
        }
        local.update { it.copy(finished = true) }
    }

    private fun back() = local.update {
        if (it.draft != baseline) it.copy(confirmDiscard = true) else it.copy(finished = true)
    }

    private fun delete() {
        val deleted = original != null && profiles.delete(original.id)
        local.update { it.copy(confirmDelete = false, finished = deleted) }
    }

    private fun canDelete(current: Profiles) = original != null && current.items.size > 1

    private fun state(current: Profiles, edited: Local) = ProfileEditorUiState(
        draft = edited.draft,
        isNew = original == null,
        savedName = baseline.name,
        hasChanges = edited.draft != baseline,
        canDelete = canDelete(current),
        confirmDiscard = edited.confirmDiscard,
        confirmDelete = edited.confirmDelete,
        finished = edited.finished
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
