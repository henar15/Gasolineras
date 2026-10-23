package com.example.gasolineras.features.lpg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.ui.components.SwitchRow
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.features.lpg.domain.LpgAnalysis
import com.example.gasolineras.features.lpg.domain.LpgConsumptions
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.lpg_consumptions_note
import com.example.gasolineras.resources.lpg_disclaimer_bifuel
import com.example.gasolineras.resources.lpg_disclaimer_dual
import com.example.gasolineras.resources.lpg_edit_car
import com.example.gasolineras.resources.lpg_limit_bad
import com.example.gasolineras.resources.lpg_limit_ok
import com.example.gasolineras.resources.lpg_mode_dual
import com.example.gasolineras.resources.lpg_mode_single
import com.example.gasolineras.resources.lpg_origin_refuels
import com.example.gasolineras.resources.lpg_origin_settings
import com.example.gasolineras.resources.lpg_use_real
import org.jetbrains.compose.resources.stringResource

/** The price at which LPG stops being worth it, the consumptions used and where they come from. */
@Composable
fun LpgConsumptionsCard(
    analysis: LpgAnalysis.Ready,
    primaryName: String,
    primaryFuel: FuelType,
    dual: Boolean,
    useReal: Boolean,
    onUseRealChange: (Boolean) -> Unit,
    onEditCar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val consumptions = analysis.consumptions
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = priceLimit(analysis, primaryName, primaryFuel), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = consumptionsNote(consumptions, primaryName, dual),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (consumptions.realAvailable) {
                SwitchRow(
                    title = stringResource(Res.string.lpg_use_real),
                    description = null,
                    active = useReal,
                    onChange = onUseRealChange
                )
            }
            TextButton(onClick = onEditCar) { Text(stringResource(Res.string.lpg_edit_car)) }
            Text(
                text = stringResource(if (dual) Res.string.lpg_disclaimer_dual else Res.string.lpg_disclaimer_bifuel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun priceLimit(analysis: LpgAnalysis.Ready, primaryName: String, primaryFuel: FuelType): String {
    val limit = analysis.comparison.lpgPriceLimit
    return if (limit > 0) {
        stringResource(
            Res.string.lpg_limit_ok,
            formatPrice(limit, FuelType.LPG),
            primaryName,
            formatPrice(analysis.bestPrimary.price, primaryFuel)
        )
    } else {
        stringResource(Res.string.lpg_limit_bad)
    }
}

@Composable
private fun consumptionsNote(consumptions: LpgConsumptions, primaryName: String, dual: Boolean): String {
    val lpgMode = if (dual) {
        stringResource(
            Res.string.lpg_mode_dual,
            formatDecimal(consumptions.lpg, 1),
            formatDecimal(consumptions.primaryInLpgMode, 1)
        )
    } else {
        stringResource(Res.string.lpg_mode_single, formatDecimal(consumptions.lpg, 1))
    }
    val origin = stringResource(
        if (consumptions.fromRefuels) Res.string.lpg_origin_refuels else Res.string.lpg_origin_settings
    )
    return stringResource(
        Res.string.lpg_consumptions_note,
        origin,
        formatDecimal(consumptions.primary, 1),
        primaryName,
        lpgMode
    )
}
