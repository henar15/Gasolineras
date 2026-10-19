package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Refuel
import com.example.gasolineras.features.garage.domain.GarageSummary
import com.example.gasolineras.features.garage.domain.ProfilesRepository
import com.example.gasolineras.features.garage.domain.RefuelsRepository
import com.example.gasolineras.features.garage.domain.garageSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** What happens on the garage screen that changes data (navigation is handled by the screen callbacks). */
sealed interface GarageEvent {
    data class ProfileChosen(val id: String) : GarageEvent
}

data class GarageUiState(
    val profiles: Profiles,
    val refuelCount: Int,
    val summary: GarageSummary
)

class GarageViewModel(
    private val profiles: ProfilesRepository,
    refuels: RefuelsRepository
) : ViewModel() {

    val uiState: StateFlow<GarageUiState> = combine(profiles.profiles, refuels.items) { current, recorded ->
        state(current, recorded.size, recorded)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        state(profiles.profiles.value, refuels.items.value.size, refuels.items.value)
    )

    fun onEvent(event: GarageEvent) {
        when (event) {
            is GarageEvent.ProfileChosen -> profiles.activate(event.id)
        }
    }

    private fun state(current: Profiles, count: Int, recorded: List<Refuel>) =
        GarageUiState(current, count, garageSummary(current.active, recorded))

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
