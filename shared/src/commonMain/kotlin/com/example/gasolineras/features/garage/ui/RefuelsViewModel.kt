package com.example.gasolineras.features.garage.ui

import com.example.gasolineras.core.domain.Vehicle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.features.garage.domain.RefuelDraft
import com.example.gasolineras.features.garage.domain.RefuelStats
import com.example.gasolineras.core.domain.RefuelsRepository
import com.example.gasolineras.features.garage.domain.newRefuelDraft
import com.example.gasolineras.features.garage.domain.refuelFuelOptions
import com.example.gasolineras.features.garage.domain.refuelStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** What happens on the refuels screen. */
sealed interface RefuelsEvent {
    data object NewRefuelOpened : RefuelsEvent

    data object NewRefuelDismissed : RefuelsEvent

    data object NewRefuelSaved : RefuelsEvent

    data class FuelSelected(val fuel: FuelType) : RefuelsEvent

    data class AmountChanged(val text: String) : RefuelsEvent

    data class PriceChanged(val text: String) : RefuelsEvent

    data class LitersChanged(val text: String) : RefuelsEvent

    data class OdometerChanged(val text: String) : RefuelsEvent

    data class FullTankChanged(val full: Boolean) : RefuelsEvent

    data class RefuelDeleted(val id: String) : RefuelsEvent

    data object ErrorDismissed : RefuelsEvent
}

data class RefuelsUiState(
    /** Most recent first. */
    val refuels: List<Refuel>,
    val stats: RefuelStats,
    val fuelOptions: List<FuelType>,
    /** Odometer of the latest refuel, shown as a hint in the form. */
    val lastOdometerKm: Int?,
    /** The new refuel being typed; null while the sheet is closed. */
    val draft: RefuelDraft?,
    /** Nothing has been read from the database yet: an empty list is not "no refuels" until this is false. */
    val loading: Boolean = false,
    /** The last write that failed; the screen shows it once and sends [RefuelsEvent.ErrorDismissed]. */
    val error: AppError? = null
)

class RefuelsViewModel(
    private val refuels: RefuelsRepository,
    private val profiles: ProfilesRepository,
    private val clock: Clock,
    private val ids: IdGenerator
) : ViewModel() {

    private val draft = MutableStateFlow<RefuelDraft?>(null)
    private val error = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<RefuelsUiState> = combine(
        refuels.items,
        profiles.profiles,
        draft,
        error
    ) { recorded, current, open, failure ->
        state(recorded, refuelFuelOptions(current.active.vehicle), open, loading = false, failure)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        state(emptyList(), refuelFuelOptions(Vehicle()), null, loading = true, null)
    )

    fun onEvent(event: RefuelsEvent) {
        when (event) {
            RefuelsEvent.NewRefuelOpened -> openDraft()
            RefuelsEvent.NewRefuelDismissed -> draft.value = null
            RefuelsEvent.NewRefuelSaved -> saveDraft()
            is RefuelsEvent.FuelSelected -> edit { it.withFuel(event.fuel) }
            is RefuelsEvent.AmountChanged -> edit { it.withAmount(event.text) }
            is RefuelsEvent.PriceChanged -> edit { it.withPrice(event.text) }
            is RefuelsEvent.LitersChanged -> edit { it.withLiters(event.text) }
            is RefuelsEvent.OdometerChanged -> edit { it.withOdometer(event.text) }
            is RefuelsEvent.FullTankChanged -> edit { it.withFullTank(event.full) }
            is RefuelsEvent.RefuelDeleted -> delete(event.id)
            RefuelsEvent.ErrorDismissed -> error.value = null
        }
    }

    private fun openDraft() {
        viewModelScope.launch {
            val options = refuelFuelOptions(profiles.profiles.first().active.vehicle)
            draft.value = newRefuelDraft(options, refuels.items.first().firstOrNull())
        }
    }

    private fun edit(change: (RefuelDraft) -> RefuelDraft) = draft.update { it?.let(change) }

    private fun saveDraft() {
        val typed = draft.value ?: return
        val refuel = typed.toRefuel(ids.next(), clock.now().toEpochMilliseconds()) ?: return
        // The sheet closes right away (a second tap finds nothing to save); if the write fails the typing comes back.
        draft.value = null
        viewModelScope.launch {
            runSuspendCatching { refuels.add(refuel) }.onFailure { e ->
                draft.update { it ?: typed }
                error.value = e.toAppError()
            }
        }
    }

    private fun delete(id: String) {
        viewModelScope.launch {
            runSuspendCatching { refuels.delete(id) }.onFailure { e -> error.value = e.toAppError() }
        }
    }

    private fun state(
        recorded: List<Refuel>,
        options: List<FuelType>,
        open: RefuelDraft?,
        loading: Boolean,
        failure: AppError?
    ) = RefuelsUiState(
        refuels = recorded,
        stats = refuelStats(recorded),
        fuelOptions = options,
        lastOdometerKm = recorded.firstOrNull()?.odometerKm,
        draft = open,
        loading = loading,
        error = failure
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
