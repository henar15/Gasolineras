package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelFamily
import com.example.gasolineras.core.domain.RealConsumption
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.FuelFamilyShape
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_consumption_value
import com.example.gasolineras.resources.lpg_consumption_car
import com.example.gasolineras.resources.lpg_consumption_measured
import com.example.gasolineras.resources.lpg_consumption_title
import org.jetbrains.compose.resources.stringResource

/**
 * What a bifuel burns on LPG: measured between the full LPG refuels when there are two, otherwise the car data with
 * how to get it measured. The range of the garage and of the route is computed with this same figure.
 */
@Composable
internal fun LpgConsumptionCard(measured: RealConsumption?, carL100: Double, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(Spacing.card), verticalArrangement = Arrangement.spacedBy(Spacing.tight)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.item)
            ) {
                FuelFamilyShape(FuelFamily.GAS, 16.dp)
                Text(
                    stringResource(Res.string.lpg_consumption_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Text(
                stringResource(Res.string.garage_consumption_value, formatDecimal(measured?.l100 ?: carL100, 1)),
                style = MaterialTheme.typography.titleLargeEmphasized
            )
            Text(
                if (measured != null) {
                    stringResource(Res.string.lpg_consumption_measured, measured.km)
                } else {
                    stringResource(Res.string.lpg_consumption_car)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
