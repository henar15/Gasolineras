package com.example.gasolineras.features.lpg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.lpg.domain.LpgAnalysis
import com.example.gasolineras.features.lpg.domain.TripOutcome
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.lpg_euros
import com.example.gasolineras.resources.lpg_trip_km
import com.example.gasolineras.resources.lpg_trip_lpg_saves
import com.example.gasolineras.resources.lpg_trip_primary_saves
import com.example.gasolineras.resources.lpg_trip_route_action
import com.example.gasolineras.resources.lpg_trip_same
import com.example.gasolineras.resources.lpg_trip_slider_description
import com.example.gasolineras.resources.lpg_trip_stops_many
import com.example.gasolineras.resources.lpg_trip_stops_once
import com.example.gasolineras.resources.lpg_trip_title
import com.example.gasolineras.resources.lpg_trip_with_lpg
import com.example.gasolineras.resources.lpg_trip_with_mixed
import com.example.gasolineras.resources.lpg_trip_only
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TRIP_STEP_KM = 10
private const val MIN_TRIP_KM = 10f
private const val MAX_TRIP_KM = 1000f

/** What a trip of the chosen length costs with each way of driving, and the LPG stops it needs. */
@Composable
fun LpgTripCard(
    analysis: LpgAnalysis.Ready,
    primaryName: String,
    dual: Boolean,
    onTripKmChange: (Int) -> Unit,
    onPlanRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val comparison = analysis.comparison
    val kmText = stringResource(Res.string.lpg_trip_km, analysis.tripKm)
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.lpg_trip_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Text(kmText, style = MaterialTheme.typography.titleMedium)
            }
            val description = stringResource(Res.string.lpg_trip_slider_description)
            Slider(
                value = analysis.tripKm.toFloat(),
                onValueChange = { onTripKmChange((it / TRIP_STEP_KM).roundToInt() * TRIP_STEP_KM) },
                valueRange = MIN_TRIP_KM..MAX_TRIP_KM,
                modifier = Modifier.semantics {
                    contentDescription = description
                    stateDescription = kmText
                }
            )
            CostRow(stringResource(Res.string.lpg_trip_only, primaryName), comparison.primaryTripCost)
            CostRow(
                label = stringResource(if (dual) Res.string.lpg_trip_with_mixed else Res.string.lpg_trip_with_lpg),
                euros = comparison.lpgTripCost
            )
            Text(
                text = tripSummary(analysis, primaryName),
                style = MaterialTheme.typography.bodyLarge
            )
            analysis.extraLpgStops?.let { stops ->
                Text(
                    text = if (stops <= 1) {
                        stringResource(Res.string.lpg_trip_stops_once, analysis.lpgRangeKm.roundToInt())
                    } else {
                        stringResource(Res.string.lpg_trip_stops_many, analysis.lpgRangeKm.roundToInt(), stops)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(onClick = onPlanRoute) { Text(stringResource(Res.string.lpg_trip_route_action)) }
            }
        }
    }
}

@Composable
private fun tripSummary(analysis: LpgAnalysis.Ready, primaryName: String): String {
    val saved = stringResource(Res.string.lpg_euros, formatDecimal(abs(analysis.comparison.tripSavings), 2))
    return when (analysis.tripOutcome) {
        TripOutcome.SAME -> stringResource(Res.string.lpg_trip_same)
        TripOutcome.LPG_SAVES -> stringResource(Res.string.lpg_trip_lpg_saves, saved)
        TripOutcome.PRIMARY_SAVES -> stringResource(Res.string.lpg_trip_primary_saves, primaryName, saved)
    }
}

@Composable
private fun CostRow(label: String, euros: Double) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            text = stringResource(Res.string.lpg_euros, formatDecimal(euros, 2)),
            style = MaterialTheme.typography.titleMedium
        )
    }
}
