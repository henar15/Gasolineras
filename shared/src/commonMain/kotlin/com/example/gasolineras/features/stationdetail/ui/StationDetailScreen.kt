package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The detail of one station with its own ViewModel: used inside the map sheet, in the right pane of two-pane mode and
 * under [DetailScreen]. [onUnavailable] is called when the station is not known, so the caller can show something else.
 */
@Composable
fun StationDetailScreen(
    viewModel: StationDetailViewModel,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    showBackAction: Boolean = onBack != null,
    onUnavailable: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)
    LaunchedEffect(state.station != null) {
        if (state.station == null) currentOnUnavailable() else viewModel.onEvent(StationDetailEvent.ScreenOpened)
    }
    StationDetailContent(
        state = state,
        onEvent = viewModel::onEvent,
        onStationClick = onStationClick,
        modifier = modifier,
        onBack = onBack,
        showBackAction = showBackAction
    )
}
