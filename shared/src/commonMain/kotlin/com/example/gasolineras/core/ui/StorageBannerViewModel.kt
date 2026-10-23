package com.example.gasolineras.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.StorageReads
import com.example.gasolineras.core.error.AppError
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the user does on the storage warning. */
sealed interface StorageBannerEvent {
    data object RetryClicked : StorageBannerEvent
}

/** [error] is the failure to show while a read of the user's data is failing, null otherwise. */
data class StorageBannerUiState(val error: AppError? = null)

/** Drives the warning shown at the root of the UI when the user's saved data cannot be read. */
class StorageBannerViewModel(private val reads: StorageReads) : ViewModel() {

    val uiState: StateFlow<StorageBannerUiState> = reads.failure
        .map { StorageBannerUiState(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            StorageBannerUiState(reads.failure.value)
        )

    fun onEvent(event: StorageBannerEvent) {
        when (event) {
            StorageBannerEvent.RetryClicked -> reads.retry()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
