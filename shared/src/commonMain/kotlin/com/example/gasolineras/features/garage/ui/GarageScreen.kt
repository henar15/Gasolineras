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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.features.garage.ui.components.LpgPromoCard
import com.example.gasolineras.features.garage.ui.components.ProfilesCard
import com.example.gasolineras.features.garage.ui.components.RefuelsSummaryCard
import com.example.gasolineras.features.garage.ui.components.VehicleHeroCard
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_title
import org.jetbrains.compose.resources.stringResource

/** The garage: the active car, all the profiles, the refuels summary and the LPG calculator link. */
@Composable
fun GarageScreen(
    viewModel: GarageViewModel,
    /** null = new car. */
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit,
    onViewLpg: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GarageScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        onEdit = onEdit,
        onViewRefuels = onViewRefuels,
        onViewLpg = onViewLpg,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
internal fun GarageScreenContent(
    state: GarageUiState,
    onEvent: (GarageEvent) -> Unit,
    onEdit: (String?) -> Unit,
    onViewRefuels: () -> Unit,
    onViewLpg: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val body: @Composable () -> Unit = {
        GarageBody(state, onEvent, onEdit, onViewRefuels, onViewLpg)
    }
    if (onBack != null) {
        ToolScreen(title = stringResource(Res.string.garage_title), onBack = onBack) { padding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.garage_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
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
    onViewRefuels: () -> Unit,
    onViewLpg: () -> Unit
) {
    val active = state.profiles.active
    VehicleHeroCard(profile = active, drivingRangeKm = state.summary.drivingRangeKm, onEdit = { onEdit(active.id) })
    ProfilesCard(
        profiles = state.profiles,
        onChoose = { onEvent(GarageEvent.ProfileChosen(it)) },
        onEdit = onEdit
    )
    RefuelsSummaryCard(refuelCount = state.refuelCount, summary = state.summary, onViewRefuels = onViewRefuels)
    LpgPromoCard(isBifuel = active.vehicle.bifuelLpg, onViewLpg = onViewLpg)
    Spacer(Modifier.height(16.dp))
}
