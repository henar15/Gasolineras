package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.features.garage.domain.ProfilesRepository
import com.example.gasolineras.features.garage.domain.RefuelDraft
import com.example.gasolineras.features.garage.domain.RefuelStats
import com.example.gasolineras.features.garage.domain.RefuelsRepository
import com.example.gasolineras.features.garage.domain.newRefuelDraft
import com.example.gasolineras.features.garage.domain.refuelFuelOptions
import com.example.gasolineras.features.garage.domain.refuelStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
}

data class RefuelsUiState(
    /** Most recent first. */
    val refuels: List<Refuel>,
    val stats: RefuelStats,
    val fuelOptions: List<FuelType>,
    /** Odometer of the latest refuel, shown as a hint in the form. */
    val lastOdometerKm: Int?,
    /** The new refuel being typed; null while the sheet is closed. */
    val draft: RefuelDraft?
)

class RefuelsViewModel(
    private val refuels: RefuelsRepository,
    private val profiles: ProfilesRepository,
    private val clock: Clock,
    private val ids: IdGenerator
) : ViewModel() {

    private val draft = MutableStateFlow<RefuelDraft?>(null)

    val uiState: StateFlow<RefuelsUiState> = combine(
        refuels.items,
        profiles.profiles,
        draft
    ) { recorded, current, open ->
        state(recorded, refuelFuelOptions(current.active.vehicle), open)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        state(refuels.items.value, refuelFuelOptions(profiles.profiles.value.active.vehicle), null)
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
            is RefuelsEvent.RefuelDeleted -> refuels.delete(event.id)
        }
    }

    private fun openDraft() {
        val options = refuelFuelOptions(profiles.profiles.value.active.vehicle)
        draft.value = newRefuelDraft(options, refuels.items.value.firstOrNull())
    }

    private fun edit(change: (RefuelDraft) -> RefuelDraft) = draft.update { it?.let(change) }

    private fun saveDraft() {
        val refuel = draft.value?.toRefuel(ids.next(), clock.now().toEpochMilliseconds()) ?: return
        refuels.add(refuel)
        draft.value = null
    }

    private fun state(recorded: List<Refuel>, options: List<FuelType>, open: RefuelDraft?) = RefuelsUiState(
        refuels = recorded,
        stats = refuelStats(recorded),
        fuelOptions = options,
        lastOdometerKm = recorded.firstOrNull()?.odometerKm,
        draft = open
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
