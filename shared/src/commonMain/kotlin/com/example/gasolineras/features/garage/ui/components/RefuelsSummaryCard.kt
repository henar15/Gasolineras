package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.costPer100Km
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.garage.domain.GarageSummary
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_consumption_km
import com.example.gasolineras.resources.garage_consumption_label
import com.example.gasolineras.resources.garage_consumption_label_lpg
import com.example.gasolineras.resources.garage_consumption_value
import com.example.gasolineras.resources.garage_cost_average
import com.example.gasolineras.resources.garage_missing_data
import com.example.gasolineras.resources.garage_missing_two
import com.example.gasolineras.resources.garage_refuels_empty
import com.example.gasolineras.resources.garage_refuels_first
import com.example.gasolineras.resources.garage_refuels_title
import com.example.gasolineras.resources.garage_spend_amount
import com.example.gasolineras.resources.garage_spend_liters
import com.example.gasolineras.resources.garage_spend_month
import com.example.gasolineras.resources.month_names
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** My refuels: the last month, the real consumption and the average cost, or an invitation to record the first one. */
@Composable
internal fun RefuelsSummaryCard(refuelCount: Int, summary: GarageSummary, onViewRefuels: () -> Unit) {
    val lastMonth = summary.lastMonth
    val consumption = summary.consumption
    val cost = summary.costPer100Km
    val monthNames = stringArrayResource(Res.array.month_names)
    Card(
        onClick = onViewRefuels,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.card),
            verticalArrangement = Arrangement.spacedBy(Spacing.group)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(AppIcons.Pump, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(Spacing.group))
                Text(
                    text = stringResource(Res.string.garage_refuels_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (refuelCount == 0) {
                Text(
                    text = stringResource(Res.string.garage_refuels_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onViewRefuels,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.tight)
                ) {
                    Text(stringResource(Res.string.garage_refuels_first))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (lastMonth != null) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.garage_spend_month, monthNames.getOrElse(lastMonth.month - 1) { "" }),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(Res.string.garage_spend_amount, formatDecimal(lastMonth.amount, 2)),
                                style = MaterialTheme.typography.titleLargeEmphasized
                            )
                            Text(
                                text = stringResource(Res.string.garage_spend_liters, formatDecimal(lastMonth.liters, 1)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (summary.consumptionWithLpg) {
                                    Res.string.garage_consumption_label_lpg
                                } else {
                                    Res.string.garage_consumption_label
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (consumption != null) {
                            Text(
                                text = stringResource(Res.string.garage_consumption_value, formatDecimal(consumption.l100, 1)),
                                style = MaterialTheme.typography.titleLargeEmphasized
                            )
                            Text(
                                text = stringResource(Res.string.garage_consumption_km, consumption.km),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = stringResource(Res.string.garage_missing_data),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(Res.string.garage_missing_two),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (cost != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.tight)
                    ) {
                        Text(
                            text = stringResource(Res.string.garage_cost_average, formatDecimal(cost, 2)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = Spacing.group, vertical = Spacing.item)
                        )
                    }
                }
            }
        }
    }
}
