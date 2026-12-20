package com.example.gasolineras.features.favorites.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.platform.AlertsControl
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.ui.components.ErrorSnackbarEffect
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.core.ui.components.rememberCurrentMinute
import com.example.gasolineras.features.favorites.ui.components.AlertsDialog
import com.example.gasolineras.features.favorites.ui.components.FavoriteRow
import com.example.gasolineras.features.favorites.ui.components.NoFavorites
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.favorites_alerts_unavailable
import com.example.gasolineras.resources.favorites_no_permission
import com.example.gasolineras.resources.favorites_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The favorites screen, driven by its [viewModel]. */
@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    alerts: AlertsControl,
    onStationClick: (String, FuelType) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noPermission = stringResource(Res.string.favorites_no_permission)

    LaunchedEffect(Unit) { viewModel.onEvent(FavoritesEvent.ScreenOpened) }
    ErrorSnackbarEffect(state.writeError, snackbar) { viewModel.onEvent(FavoritesEvent.ErrorDismissed) }
    // The background check only exists while there is some favorite with a threshold.
    LaunchedEffect(state.favorites) { alerts.scheduleWork(state.favorites.any { it.threshold != null }) }

    FavoritesScreenContent(
        state = state,
        alertsAvailable = alerts.available,
        snackbar = snackbar,
        onEvent = viewModel::onEvent,
        onAlertSave = { fresh ->
            viewModel.onEvent(FavoritesEvent.AlertSaved(fresh))
            if (fresh.threshold != null) {
                alerts.requestPermission { granted ->
                    if (!granted) scope.launch { snackbar.showSnackbar(noPermission) }
                }
            }
        },
        onStationClick = { id ->
            state.favorites.firstOrNull { it.id == id }?.let { onStationClick(id, it.fuel) }
        },
        onBack = onBack
    )
}

@Composable
internal fun FavoritesScreenContent(
    state: FavoritesUiState,
    alertsAvailable: Boolean,
    snackbar: SnackbarHostState,
    onEvent: (FavoritesEvent) -> Unit,
    onAlertSave: (Favorite) -> Unit,
    onStationClick: (String) -> Unit,
    onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<Favorite?>(null) }

    ToolScreen(
        title = stringResource(Res.string.favorites_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbar, Modifier.aboveNotices()) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.loading) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen))
            if (state.favorites.isEmpty()) {
                // Until the list is read, an empty list is not "no favorites".
                if (state.listLoaded) NoFavorites(onExplore = onBack, modifier = Modifier.weight(1f))
                return@Column
            }
            FavoritesList(
                state = state,
                alertsAvailable = alertsAvailable,
                onStationClick = onStationClick,
                onAlert = { editing = it },
                onDelete = { onEvent(FavoritesEvent.FavoriteRemoved(it)) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    editing?.let { favorite ->
        AlertsDialog(
            f = favorite,
            station = state.stations[favorite.id],
            onSave = { fresh ->
                editing = null
                onAlertSave(fresh)
            },
            onClose = { editing = null }
        )
    }
}

@Composable
private fun FavoritesList(
    state: FavoritesUiState,
    alertsAvailable: Boolean,
    onStationClick: (String) -> Unit,
    onAlert: (Favorite) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMinute = rememberCurrentMinute()
    LazyColumn(
        contentPadding = PaddingValues(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.item),
        modifier = modifier
    ) {
        state.error?.let { error ->
            item {
                Text(
                    error.asString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        items(state.favorites, key = { it.id }) { favorite ->
            FavoriteRow(
                f = favorite,
                station = state.stations[favorite.id],
                alertsAvailable = alertsAvailable,
                currentMinute = currentMinute,
                onClick = { onStationClick(favorite.id) },
                onAlert = { onAlert(favorite) },
                onDelete = { onDelete(favorite.id) }
            )
        }
        if (!alertsAvailable) {
            item {
                Text(
                    stringResource(Res.string.favorites_alerts_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
