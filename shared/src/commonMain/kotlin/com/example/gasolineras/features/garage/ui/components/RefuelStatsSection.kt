package com.example.gasolineras.features.garage.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.MonthlySpend
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.itemOrBlank
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.garage.domain.FuelConsumption
import com.example.gasolineras.features.garage.domain.RefuelStats
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.garage_consumption_km
import com.example.gasolineras.resources.garage_consumption_value
import com.example.gasolineras.resources.garage_missing_two
import com.example.gasolineras.resources.garage_spend_amount
import com.example.gasolineras.resources.month_names
import com.example.gasolineras.resources.refuels_by_month
import com.example.gasolineras.resources.refuels_consumption_title
import com.example.gasolineras.resources.refuels_cost_detail
import com.example.gasolineras.resources.refuels_cost_title
import com.example.gasolineras.resources.refuels_cost_value
import com.example.gasolineras.resources.refuels_month_year
import com.example.gasolineras.resources.refuels_spend_liters
import com.example.gasolineras.resources.refuels_spend_title
import com.example.gasolineras.resources.refuels_value_none
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private const val MONTHS_SHOWN = 6

/** Real consumption per fuel, the average cost, the latest month and the spend per month. */
@Composable
fun RefuelStatsSection(stats: RefuelStats, modifier: Modifier = Modifier) {
    val monthNames = stringArrayResource(Res.array.month_names)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
            verticalArrangement = Arrangement.spacedBy(Spacing.item)
        ) {
            stats.consumptions.forEach { ConsumptionMetric(it) }
            stats.costPer100Km?.let {
                Metric(
                    title = stringResource(Res.string.refuels_cost_title),
                    value = stringResource(Res.string.refuels_cost_value, formatDecimal(it, 2)),
                    detail = stringResource(Res.string.refuels_cost_detail)
                )
            }
            stats.months.firstOrNull()?.let { month ->
                Metric(
                    title = stringResource(Res.string.refuels_spend_title, monthNames.itemOrBlank(month.month - 1)),
                    value = stringResource(Res.string.garage_spend_amount, formatDecimal(month.amount, 2)),
                    detail = stringResource(Res.string.refuels_spend_liters, formatDecimal(month.liters, 1))
                )
            }
        }
        if (stats.months.size > 1) MonthlyBreakdown(stats.months.take(MONTHS_SHOWN), monthNames)
    }
}

@Composable
private fun ConsumptionMetric(entry: FuelConsumption) {
    val texts = LocalFormatTexts.current
    val real = entry.consumption
    Metric(
        title = stringResource(Res.string.refuels_consumption_title, texts.fuelLabel(entry.fuel)),
        value = real?.let { stringResource(Res.string.garage_consumption_value, formatDecimal(it.l100, 1)) }
            ?: stringResource(Res.string.refuels_value_none),
        detail = real?.let { stringResource(Res.string.garage_consumption_km, it.km) }
            ?: stringResource(Res.string.garage_missing_two)
    )
}

@Composable
private fun MonthlyBreakdown(months: List<MonthlySpend>, monthNames: List<String>) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.card),
            verticalArrangement = Arrangement.spacedBy(Spacing.tight)
        ) {
            Text(
                text = stringResource(Res.string.refuels_by_month),
                style = MaterialTheme.typography.titleSmall
            )
            months.forEach { month ->
                Row {
                    Text(
                        text = stringResource(
                            Res.string.refuels_month_year,
                            monthNames.itemOrBlank(month.month - 1).replaceFirstChar { it.uppercase() },
                            month.year
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(Res.string.garage_spend_amount, formatDecimal(month.amount, 2))
                    )
                }
            }
        }
    }
}

@Composable
private fun Metric(title: String, value: String, detail: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.widthIn(min = 156.dp).padding(Spacing.card),
            verticalArrangement = Arrangement.spacedBy(Spacing.line)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 2)
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(detail, style = MaterialTheme.typography.labelSmall)
        }
    }
}
