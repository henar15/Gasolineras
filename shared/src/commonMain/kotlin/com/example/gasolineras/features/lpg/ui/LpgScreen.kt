package com.example.gasolineras.features.lpg.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.theme.components.ToolScreen
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.lpg.domain.LpgAnalysis
import com.example.gasolineras.features.lpg.ui.components.LpgConsumptionsCard
import com.example.gasolineras.features.lpg.ui.components.LpgFuelCard
import com.example.gasolineras.features.lpg.ui.components.LpgNotice
import com.example.gasolineras.features.lpg.ui.components.LpgTripCard
import com.example.gasolineras.features.lpg.ui.components.LpgVerdict
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.lpg_card_consumption_dual
import com.example.gasolineras.resources.lpg_card_consumption_single
import com.example.gasolineras.resources.lpg_card_mixed
import com.example.gasolineras.resources.lpg_card_only
import com.example.gasolineras.resources.lpg_error_title
import com.example.gasolineras.resources.lpg_location_action
import com.example.gasolineras.resources.lpg_location_text
import com.example.gasolineras.resources.lpg_location_title
import com.example.gasolineras.resources.lpg_lpg_name
import com.example.gasolineras.resources.lpg_mixed_name
import com.example.gasolineras.resources.lpg_no_base_title
import com.example.gasolineras.resources.lpg_no_lpg_title
import com.example.gasolineras.resources.lpg_no_stations_text
import com.example.gasolineras.resources.lpg_radius_chip
import com.example.gasolineras.resources.lpg_radius_label
import com.example.gasolineras.resources.lpg_retry
import com.example.gasolineras.resources.lpg_setup_action
import com.example.gasolineras.resources.lpg_setup_text
import com.example.gasolineras.resources.lpg_setup_title
import com.example.gasolineras.resources.lpg_title
import org.jetbrains.compose.resources.stringResource

/** Is LPG worth it for my car? Compares the base fuel with LPG using the stations around the user. */
@Composable
fun LpgScreen(
    viewModel: LpgViewModel,
    onRequestLocation: () -> Unit,
    onEditCar: () -> Unit,
    onActivateBifuel: () -> Unit,
    onPlanRoute: () -> Unit,
    onStationClick: (String, FuelType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onEvent(LpgEvent.ScreenOpened) }
    LpgScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        onRequestLocation = onRequestLocation,
        onEditCar = onEditCar,
        onActivateBifuel = onActivateBifuel,
        onPlanRoute = onPlanRoute,
        onStationClick = onStationClick,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
internal fun LpgScreenContent(
    state: LpgUiState,
    onEvent: (LpgEvent) -> Unit,
    onRequestLocation: () -> Unit,
    onEditCar: () -> Unit,
    onActivateBifuel: () -> Unit,
    onPlanRoute: () -> Unit,
    onStationClick: (String, FuelType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vehicle = state.vehicle
    val primaryName = vehicle.baseFuel.shortName
    ToolScreen(title = stringResource(Res.string.lpg_title, primaryName), onBack = onBack) { padding ->
        Column(
            modifier = modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                !vehicle.bifuelLpg -> LpgNotice(
                    title = stringResource(Res.string.lpg_setup_title),
                    text = stringResource(Res.string.lpg_setup_text)
                ) { Button(onClick = onActivateBifuel) { Text(stringResource(Res.string.lpg_setup_action)) } }
                !state.hasPosition -> LpgNotice(
                    title = stringResource(Res.string.lpg_location_title),
                    text = stringResource(Res.string.lpg_location_text, primaryName)
                ) { Button(onClick = onRequestLocation) { Text(stringResource(Res.string.lpg_location_action)) } }
                else -> {
                    RadiusSelector(state.radiusKm) { onEvent(LpgEvent.RadiusSelected(it)) }
                    Comparison(state, onEvent, onEditCar, onPlanRoute, onStationClick)
                }
            }
        }
    }
}

@Composable
private fun RadiusSelector(selected: Int, onSelect: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(Res.string.lpg_radius_label), style = MaterialTheme.typography.labelLarge)
        LPG_RADII_KM.forEach { km ->
            FilterChip(
                selected = selected == km,
                onClick = { onSelect(km) },
                label = { Text(stringResource(Res.string.lpg_radius_chip, km)) },
                shape = CircleShape
            )
        }
    }
}

@Composable
private fun ColumnScope.Comparison(
    state: LpgUiState,
    onEvent: (LpgEvent) -> Unit,
    onEditCar: () -> Unit,
    onPlanRoute: () -> Unit,
    onStationClick: (String, FuelType) -> Unit
) {
    val error = state.error
    val analysis = state.analysis
    when {
        state.loading && state.options.isEmpty ->
            LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(64.dp))
        error != null -> LpgNotice(
            title = stringResource(Res.string.lpg_error_title),
            text = error.asString()
        ) { Button(onClick = { onEvent(LpgEvent.RetryClicked) }) { Text(stringResource(Res.string.lpg_retry)) } }
        analysis is LpgAnalysis.NoStations -> NoStationsNotice(analysis, state)
        analysis is LpgAnalysis.Ready ->
            ReadyComparison(analysis, state, onEvent, onEditCar, onPlanRoute, onStationClick)
    }
}

@Composable
private fun NoStationsNotice(analysis: LpgAnalysis.NoStations, state: LpgUiState) {
    val primaryName = state.vehicle.baseFuel.shortName
    LpgNotice(
        title = if (analysis.lpgMissing) {
            stringResource(Res.string.lpg_no_lpg_title, state.radiusKm)
        } else {
            stringResource(Res.string.lpg_no_base_title, primaryName)
        },
        text = stringResource(Res.string.lpg_no_stations_text, primaryName)
    )
}

@Composable
private fun ColumnScope.ReadyComparison(
    analysis: LpgAnalysis.Ready,
    state: LpgUiState,
    onEvent: (LpgEvent) -> Unit,
    onEditCar: () -> Unit,
    onPlanRoute: () -> Unit,
    onStationClick: (String, FuelType) -> Unit
) {
    val vehicle = state.vehicle
    val dual = false // TODO(R6f UI): remove the dual branch
    val primaryName = vehicle.baseFuel.shortName
    val consumptions = analysis.consumptions
    LpgVerdict(
        analysis = analysis,
        primaryName = primaryName.replaceFirstChar { it.uppercase() },
        lpgName = stringResource(if (dual) Res.string.lpg_mixed_name else Res.string.lpg_lpg_name)
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LpgFuelCard(
            title = stringResource(Res.string.lpg_card_only, vehicle.baseFuel.label),
            fuel = vehicle.baseFuel,
            best = analysis.bestPrimary,
            nearest = state.options.primary.firstOrNull(),
            cost100 = analysis.comparison.primaryCost100,
            consumption = stringResource(
                Res.string.lpg_card_consumption_single,
                formatDecimal(consumptions.primary, 1)
            ),
            wins = analysis.primaryWins,
            onStationClick = onStationClick,
            modifier = Modifier.weight(1f)
        )
        LpgFuelCard(
            title = stringResource(if (dual) Res.string.lpg_card_mixed else Res.string.lpg_lpg_name),
            fuel = FuelType.LPG,
            best = analysis.bestLpg,
            nearest = state.options.lpg.firstOrNull(),
            cost100 = analysis.comparison.lpgCost100,
            consumption = lpgConsumptionText(analysis, dual),
            wins = analysis.lpgWins,
            onStationClick = onStationClick,
            modifier = Modifier.weight(1f)
        )
    }
    LpgTripCard(
        analysis = analysis,
        primaryName = primaryName,
        dual = dual,
        onTripKmChange = { onEvent(LpgEvent.TripKmChanged(it)) },
        onPlanRoute = onPlanRoute
    )
    LpgConsumptionsCard(
        analysis = analysis,
        primaryName = primaryName,
        primaryFuel = vehicle.baseFuel,
        dual = dual,
        useReal = state.useRealConsumption,
        onUseRealChange = { onEvent(LpgEvent.UseRealConsumptionChanged(it)) },
        onEditCar = onEditCar
    )
}

@Composable
private fun lpgConsumptionText(analysis: LpgAnalysis.Ready, dual: Boolean): String {
    val consumptions = analysis.consumptions
    return if (dual) {
        stringResource(
            Res.string.lpg_card_consumption_dual,
            formatDecimal(consumptions.lpg, 1),
            formatDecimal(consumptions.primaryInLpgMode, 1)
        )
    } else {
        stringResource(Res.string.lpg_card_consumption_single, formatDecimal(consumptions.lpg, 1))
    }
}
