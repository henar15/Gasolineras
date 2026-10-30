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
import com.example.gasolineras.features.garage.domain.searchFuelAfter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    /** A new car needs a name; an existing one may keep none and then shows the default name of the language. */
    val validName: Boolean get() = !isNew || draft.name.isNotBlank()
}

/**
 * Edits the car [profileId], or a new one when it is null. The car is read when the screen opens
 * ([ProfileEditorEvent.ScreenOpened]), not in the constructor.
 */
class ProfileEditorViewModel(
    private val profiles: ProfilesRepository,
    private val profileId: String?,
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
    private val drafts = EditorDraftStore(savedState)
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
            is ProfileEditorEvent.Edit -> {
                local.update { it.copy(draft = it.draft.edited(event)) }
                drafts.save(local.value.draft)
            }
            ProfileEditorEvent.SaveClicked -> save()
            ProfileEditorEvent.BackClicked -> back()
            ProfileEditorEvent.DiscardConfirmed -> {
                drafts.clear()
                local.update { it.copy(confirmDiscard = false, finished = true) }
            }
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
            // An id that no longer exists leaves at once.
            local.value = Local(loaded = true, draft = drafts.restore(baseline.id) ?: baseline, finished = missing)
        }
    }

    private fun VehicleProfile.edited(event: ProfileEditorEvent.Edit): VehicleProfile = when (event) {
        is ProfileEditorEvent.NameChanged -> copy(name = event.text.take(MAX_PROFILE_NAME_LENGTH))
        is ProfileEditorEvent.TypeSelected -> copy(type = event.type)
        is ProfileEditorEvent.FuelSelected -> copy(search = search.copy(fuel = event.fuel))
        is ProfileEditorEvent.VehicleChanged ->
            copy(
                vehicle = event.vehicle,
                search = search.copy(fuel = searchFuelAfter(vehicle, event.vehicle, search.fuel))
            )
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
        if (profileId == null && draft.name.isBlank()) return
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

    private fun back() {
        if (local.value.draft != baseline) {
            local.update { it.copy(confirmDiscard = true) }
        } else {
            drafts.clear()
            local.update { it.copy(finished = true) }
        }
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
                .onSuccess { done ->
                    if (done) drafts.clear()
                    local.update { it.copy(saving = false, finished = done) }
                }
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

        /** A new car starts from the defaults with an empty name; it is also the placeholder while loading. */
        val BLANK: VehicleProfile = initialProfile(Vehicle(), "").copy(name = "")
    }
}
