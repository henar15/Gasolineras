package com.example.gasolineras.features.garage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.ErrorSnackbarEffect
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.features.garage.ui.components.NewRefuelSheet
import com.example.gasolineras.features.garage.ui.components.NoRefuels
import com.example.gasolineras.features.garage.ui.components.RefuelRow
import com.example.gasolineras.features.garage.ui.components.RefuelStatsSection
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.refuels_add
import com.example.gasolineras.resources.refuels_title
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.stringResource

/** The recorded refuels with their stats, and the form to record a new one. */
@Composable
fun RefuelsScreen(viewModel: RefuelsViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RefuelsScreenContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
internal fun RefuelsScreenContent(
    state: RefuelsUiState,
    onEvent: (RefuelsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbarEffect(state.error, snackbar) { onEvent(RefuelsEvent.ErrorDismissed) }
    // Until the list is read, an empty list is not "no refuels".
    val empty = state.refuels.isEmpty() && !state.loading
    ToolScreen(
        title = stringResource(Res.string.refuels_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbar, Modifier.aboveNotices()) },
        floating = {
            // With the empty state on screen its own button is the only action.
            if (!empty) {
                val addLabel = stringResource(Res.string.refuels_add)
                ExtendedFloatingActionButton(
                    onClick = { onEvent(RefuelsEvent.NewRefuelOpened) },
                    modifier = Modifier.semantics { contentDescription = addLabel },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(addLabel) }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { RefuelStatsSection(state.stats) }
            if (empty) {
                item { NoRefuels(onAdd = { onEvent(RefuelsEvent.NewRefuelOpened) }) }
            }
            items(state.refuels, key = { it.id }) { refuel ->
                RefuelRow(
                    refuel = refuel,
                    onDelete = {
                        haptics.confirm()
                        onEvent(RefuelsEvent.RefuelDeleted(refuel.id))
                    }
                )
            }
        }
    }
    state.draft?.let { draft ->
        NewRefuelSheet(
            draft = draft,
            fuelOptions = state.fuelOptions,
            lastOdometerKm = state.lastOdometerKm,
            onEvent = onEvent
        )
    }
}
