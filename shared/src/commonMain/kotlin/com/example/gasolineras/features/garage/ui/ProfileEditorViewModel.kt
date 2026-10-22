package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.runSuspendCatching
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** What happens on the car editor. Once the editor has finished every event is ignored (a double tap does nothing). */
sealed interface ProfileEditorEvent {
    /** The screen appears: read the car being edited (once) and start the draft from it. Safe to send again. */
    data object ScreenOpened : ProfileEditorEvent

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

    data object ErrorDismissed : ProfileEditorEvent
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
    val finished: Boolean = false,
    /** The car has not been read yet: the form is not shown until it is. */
    val loading: Boolean = false,
    /** A save or delete is in flight: further taps do nothing. */
    val saving: Boolean = false,
    /** The last save or delete that failed; the screen shows it once and sends [ProfileEditorEvent.ErrorDismissed]. */
    val error: AppError? = null
) {
    val validName: Boolean get() = draft.name.isNotBlank()
}

/**
 * Edits the car [profileId], or a new one when it is null. With [startBifuel] the draft starts as bifuel as a pending
 * change (nothing is saved until "Save"). The car is read when the screen opens ([ProfileEditorEvent.ScreenOpened]),
 * not in the constructor.
 */
class ProfileEditorViewModel(
    private val profiles: ProfilesRepository,
    private val profileId: String?,
    private val startBifuel: Boolean,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private data class Local(
        val loaded: Boolean = false,
        val draft: VehicleProfile = BLANK,
        val confirmDiscard: Boolean = false,
        val confirmDelete: Boolean = false,
        val finished: Boolean = false,
        val saving: Boolean = false,
        val error: AppError? = null
    )

    /** The stored car being edited; null for a new one (or an id that no longer exists). Set when the screen opens. */
    private var original: VehicleProfile? = null
    private var baseline: VehicleProfile = BLANK
    private var started = false
    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<ProfileEditorUiState> = combine(profiles.profiles, local) { current, edited ->
        state(current, edited)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        state(null, local.value)
    )

    fun onEvent(event: ProfileEditorEvent) {
        val current = local.value
        when {
            current.finished -> Unit
            event == ProfileEditorEvent.ScreenOpened -> start()
            event == ProfileEditorEvent.ErrorDismissed -> local.update { it.copy(error = null) }
            // Before the car is read, or while a save is in flight, nothing else does anything.
            !current.loaded || current.saving -> Unit
            else -> dispatch(event)
        }
    }

    private fun dispatch(event: ProfileEditorEvent) {
        when (event) {
            is ProfileEditorEvent.Edit -> edit(event)
            ProfileEditorEvent.SaveClicked -> save()
            ProfileEditorEvent.BackClicked -> back()
            ProfileEditorEvent.DiscardConfirmed -> local.update { it.copy(confirmDiscard = false).finished() }
            ProfileEditorEvent.DiscardDismissed -> local.update { it.copy(confirmDiscard = false) }
            ProfileEditorEvent.DeleteClicked -> requestDelete()
            ProfileEditorEvent.DeleteConfirmed -> delete()
            ProfileEditorEvent.DeleteDismissed -> local.update { it.copy(confirmDelete = false) }
            ProfileEditorEvent.ScreenOpened, ProfileEditorEvent.ErrorDismissed -> Unit
        }
    }

    private fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            val stored = profileId?.let { id -> profiles.profiles.first().items.firstOrNull { it.id == id } }
            original = stored
            baseline = stored ?: BLANK
            val missing = profileId != null && stored == null
            val loaded = Local(loaded = true, draft = restoredDraft() ?: startingDraft())
            // An id that no longer exists leaves at once.
            local.value = if (missing) loaded.finished() else loaded
        }
    }

    private fun startingDraft(): VehicleProfile =
        if (startBifuel) baseline.copy(vehicle = baseline.vehicle.copy(bifuelLpg = true)) else baseline

    /** The draft the system saved before killing the process, if it is still about the car being edited. */
    private fun restoredDraft(): VehicleProfile? {
        val text = savedState.get<String>(DRAFT_KEY) ?: return null
        val draft = try {
            DRAFT_JSON.decodeFromString<VehicleProfile>(text)
        } catch (_: IllegalArgumentException) {
            // SerializationException included: a saved state that cannot be read is the same as none.
            return null
        }
        return draft.takeIf { it.id == baseline.id }
    }

    private fun edit(event: ProfileEditorEvent.Edit) {
        local.update { it.copy(draft = it.draft.edited(event)) }
        savedState[DRAFT_KEY] = DRAFT_JSON.encodeToString(local.value.draft)
    }

    /** The editor is done: the saved draft is no longer wanted. */
    private fun Local.finished(): Local {
        savedState.remove<String>(DRAFT_KEY)
        return copy(finished = true)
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
        viewModelScope.launch {
            val allowed = canDelete(profiles.profiles.first())
            local.update { it.copy(confirmDelete = allowed) }
        }
    }

    private fun save() {
        val draft = local.value.draft
        if (draft.name.isBlank()) return
        val named = draft.copy(name = draft.name.trim())
        val stored = original
        write {
            if (stored == null) {
                profiles.createAndActivate(named.name, named.type, named.vehicle, named.search)
            } else {
                profiles.refresh(named)
            }
            true
        }
    }

    private fun back() = local.update {
        if (it.draft != baseline) it.copy(confirmDiscard = true) else it.finished()
    }

    private fun delete() {
        val stored = original ?: return
        local.update { it.copy(confirmDelete = false) }
        write { profiles.delete(stored.id) }
    }

    /**
     * Runs a change and leaves the screen only once it was stored (the screen follows the state: if it left first, the
     * ViewModel would be cleared and the write cancelled). [change] returns whether the editor is done.
     */
    private fun write(change: suspend () -> Boolean) {
        local.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            runSuspendCatching { change() }
                .onSuccess { done -> local.update { it.copy(saving = false).let { l -> if (done) l.finished() else l } } }
                .onFailure { e -> local.update { it.copy(saving = false, error = e.toAppError()) } }
        }
    }

    private fun canDelete(current: Profiles) = original != null && current.items.size > 1

    private fun state(current: Profiles?, edited: Local) = ProfileEditorUiState(
        draft = edited.draft,
        isNew = profileId == null,
        savedName = baseline.name,
        hasChanges = edited.draft != baseline,
        canDelete = current != null && canDelete(current),
        confirmDiscard = edited.confirmDiscard,
        confirmDelete = edited.confirmDelete,
        finished = edited.finished,
        loading = !edited.loaded,
        saving = edited.saving,
        error = edited.error
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L

        /** Where the draft is kept in the saved state of the entry (it survives the process being killed). */
        const val DRAFT_KEY = "profile_editor_draft"
        val DRAFT_JSON = Json { ignoreUnknownKeys = true }

        /** A new car starts from the defaults with an empty name; it is also the placeholder while loading. */
        val BLANK: VehicleProfile = initialProfile(Vehicle(), "").copy(name = "")
    }
}
