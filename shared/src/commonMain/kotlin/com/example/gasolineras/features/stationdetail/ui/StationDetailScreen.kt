package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import com.example.gasolineras.core.ui.components.ErrorSnackbarEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.detail_share_copied
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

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
    LaunchedEffect(viewModel, state.station != null) {
        if (state.station == null) currentOnUnavailable() else viewModel.onEvent(StationDetailEvent.ScreenOpened)
    }
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbarEffect(state.error, snackbar) { viewModel.onEvent(StationDetailEvent.ErrorDismissed) }
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(Res.string.detail_share_copied)
    Box(modifier) {
        StationDetailContent(
            state = state,
            onEvent = viewModel::onEvent,
            onStationClick = onStationClick,
            modifier = Modifier.fillMaxSize(),
            onBack = onBack,
            showBackAction = showBackAction,
            onShareCopy = { scope.launch { snackbar.showSnackbar(copiedText) } }
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).aboveNotices())
    }
}
