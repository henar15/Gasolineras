package com.example.gasolineras.features.favorites.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.core.domain.LoadArea
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.StationRepository
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FavoritesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What happens on the favorites screen. */
sealed interface FavoritesEvent {
    /** The screen appears: download today's prices of the favorites. */
    data object ScreenOpened : FavoritesEvent

    data class FavoriteRemoved(val id: String) : FavoritesEvent

    /** The alert dialog was confirmed. A null threshold in [favorite] removes the alert. */
    data class AlertSaved(val favorite: Favorite) : FavoritesEvent

    data object ErrorDismissed : FavoritesEvent
}

data class FavoritesUiState(
    val favorites: List<Favorite> = emptyList(),
    /** Current detail of each favorite (today's prices), by id. */
    val stations: Map<String, Station> = emptyMap(),
    /** Downloading today's prices. */
    val loading: Boolean = false,
    /** The download failed. */
    val error: AppError? = null,
    /** The list has been read from the database: an empty list means "no favorites" only once this is true. */
    val listLoaded: Boolean = false,
    /** The last change that could not be saved; the screen shows it once and sends [FavoritesEvent.ErrorDismissed]. */
    val writeError: AppError? = null
)

/** Downloads only the provinces of the favorites to show their price today. */
class FavoritesViewModel(
    private val repository: StationRepository,
    private val favorites: FavoritesRepository
) : ViewModel() {

    private data class Remote(
        val stations: Map<String, Station> = emptyMap(),
        val loading: Boolean = false,
        val error: AppError? = null
    )

    private val remote = MutableStateFlow(Remote())
    private val writeError = MutableStateFlow<AppError?>(null)

    val uiState: StateFlow<FavoritesUiState> = combine(favorites.items, remote, writeError) { items, remote, failure ->
        FavoritesUiState(items, remote.stations, remote.loading, remote.error, listLoaded = true, writeError = failure)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FavoritesUiState())

    fun onEvent(event: FavoritesEvent) {
        when (event) {
            FavoritesEvent.ScreenOpened -> load()
            is FavoritesEvent.FavoriteRemoved -> write { favorites.removeItem(event.id) }
            is FavoritesEvent.AlertSaved -> write { favorites.refresh(event.favorite.copy(notified = false)) }
            FavoritesEvent.ErrorDismissed -> writeError.value = null
        }
    }

    private fun write(change: suspend () -> Unit) {
        viewModelScope.launch {
            runSuspendCatching { change() }.onFailure { e -> writeError.value = e.toAppError() }
        }
    }

    private fun load() {
        viewModelScope.launch {
            val provinces = favorites.items.first().map { it.provinceId }.toSet()
            if (provinces.isEmpty()) return@launch
            remote.update { it.copy(loading = true, error = null) }
            runSuspendCatching { repository.load(LoadArea.Provinces(provinces)) }
                .onSuccess { listing ->
                    val ids = favorites.items.first().map { it.id }.toSet()
                    remote.update {
                        val current = listing.stations.filter { s -> s.id in ids }.associateBy(Station::id)
                        it.copy(loading = false, stations = current)
                    }
                }
                .onFailure { e -> remote.update { it.copy(loading = false, error = e.toAppError()) } }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
