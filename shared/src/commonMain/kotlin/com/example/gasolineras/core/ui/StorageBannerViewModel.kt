package com.example.gasolineras.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.StorageOwnership
import com.example.gasolineras.core.domain.StorageReads
import com.example.gasolineras.core.error.AppError
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** What the user does on the storage warning. */
sealed interface StorageBannerEvent {
    data object RetryClicked : StorageBannerEvent
}

/**
 * [error] is the failure to show while the user's data cannot be used, null otherwise.
 * [canRetry] is false when retrying cannot help: another tab holds the database.
 */
data class StorageBannerUiState(val error: AppError? = null, val canRetry: Boolean = true)

/** Drives the warning shown at the root of the UI when the user's saved data cannot be read. */
class StorageBannerViewModel(
    private val reads: StorageReads,
    private val ownership: StorageOwnership
) : ViewModel() {

    val uiState: StateFlow<StorageBannerUiState> = combine(reads.failure, ownership.heldElsewhere, ::bannerState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            bannerState(reads.failure.value, ownership.heldElsewhere.value)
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

/** Another tab holding the database explains every failure of this one, and retrying cannot fix it. */
private fun bannerState(failure: AppError.StorageReadFailure?, heldElsewhere: Boolean): StorageBannerUiState =
    if (heldElsewhere) {
        StorageBannerUiState(AppError.StorageInOtherTab(), canRetry = false)
    } else {
        StorageBannerUiState(failure)
    }
