package com.example.gasolineras.features.garage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.ErrorSnackbarEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.features.garage.ui.components.LpgConsumptionCard
import com.example.gasolineras.features.garage.ui.components.ProfilesCard
import com.example.gasolineras.features.garage.ui.components.RefuelsSummaryCard
import com.example.gasolineras.features.garage.ui.components.VehicleHeroCard
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_title
import org.jetbrains.compose.resources.stringResource

/** The garage: the active car, all the profiles, and the refuels summary. */
@Composable
fun GarageScreen(
    viewModel: GarageViewModel,
    /** null = new car. */
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ErrorSnackbarEffect(state.error, snackbar) { viewModel.onEvent(GarageEvent.ErrorDismissed) }
    Box(modifier) {
        GarageScreenContent(
            state = state,
            onEvent = viewModel::onEvent,
            onEdit = onEdit,
            onViewRefuels = onViewRefuels,
            onBack = onBack,
            modifier = Modifier.fillMaxSize()
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().aboveNotices())
    }
}

@Composable
internal fun GarageScreenContent(
    state: GarageUiState,
    onEvent: (GarageEvent) -> Unit,
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val body: @Composable () -> Unit = {
        GarageBody(state, onEvent, onEdit, onViewRefuels)
    }
    if (onBack != null) {
        ToolScreen(title = stringResource(Res.string.garage_title), onBack = onBack) { padding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.screen),
                verticalArrangement = Arrangement.spacedBy(Spacing.block)
            ) {
                body()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.block)
        ) {
            Text(
                text = stringResource(Res.string.garage_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                modifier = Modifier
                    .padding(top = Spacing.item)
                    .semantics { heading() }
            )
            body()
        }
    }
}

@Composable
private fun GarageBody(
    state: GarageUiState,
    onEvent: (GarageEvent) -> Unit,
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit
) {
    // Until the cars are read there is nothing to show.
    val profiles = state.profiles ?: return
    val active = profiles.active
    VehicleHeroCard(profile = active, drivingRangeKm = state.summary.drivingRangeKm, onEdit = { onEdit(active.id) })
    ProfilesCard(
        profiles = profiles,
        onChoose = { onEvent(GarageEvent.ProfileChosen(it)) },
        onEdit = onEdit
    )
    RefuelsSummaryCard(
        refuelCount = state.refuelCount,
        summary = state.summary,
        onViewRefuels = onViewRefuels
    )
    if (active.vehicle.bifuelLpg) {
        LpgConsumptionCard(measured = state.summary.lpgConsumption, carL100 = active.vehicle.lpgConsumptionL100)
    }
    Spacer(Modifier.height(Spacing.block))
}
