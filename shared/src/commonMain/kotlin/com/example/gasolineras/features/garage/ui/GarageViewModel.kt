package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.core.domain.RefuelsRepository
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.garage.domain.GarageSummary
import com.example.gasolineras.features.garage.domain.garageSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What happens on the garage screen that changes data (navigation is handled by the screen callbacks). */
sealed interface GarageEvent {
    data class ProfileChosen(val id: String) : GarageEvent

    data object ErrorDismissed : GarageEvent
}

data class GarageUiState(
    /** null until the cars have been read from the database. */
    val profiles: Profiles?,
    val refuelCount: Int,
    val summary: GarageSummary,
    /** The cars and the refuels have not been read yet. */
    val loading: Boolean = false,
    /** The last change that could not be saved; the screen shows it once and sends [GarageEvent.ErrorDismissed]. */
    val error: AppError? = null
)

class GarageViewModel(
    private val profiles: ProfilesRepository,
    refuels: RefuelsRepository
) : ViewModel() {

    private val error = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<GarageUiState> =
        combine(profiles.profiles, refuels.items, error) { current, recorded, failure ->
            GarageUiState(current, recorded.size, summary(current, recorded), loading = false, error = failure)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            GarageUiState(profiles = null, refuelCount = 0, summary = summary(null, emptyList()), loading = true)
        )

    fun onEvent(event: GarageEvent) {
        when (event) {
            is GarageEvent.ProfileChosen -> choose(event.id)
            GarageEvent.ErrorDismissed -> error.value = null
        }
    }

    private fun choose(id: String) {
        viewModelScope.launch {
            runSuspendCatching { profiles.activate(id) }.onFailure { e -> error.value = e.toAppError() }
        }
    }

    /** Without cars yet the summary is computed for a placeholder car; nothing shows it while [GarageUiState.loading]. */
    private fun summary(current: Profiles?, recorded: List<Refuel>): GarageSummary =
        garageSummary(current?.active ?: initialProfile(Vehicle(), ""), recorded)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
