package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.features.stationdetail.domain.PRICE_TOLERANCE
import com.example.gasolineras.features.stationdetail.domain.PricePoint
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_retry
import com.example.gasolineras.resources.detail_price_delta
import com.example.gasolineras.resources.detail_trend_empty
import com.example.gasolineras.resources.detail_trend_error
import com.example.gasolineras.resources.detail_trend_stable
import com.example.gasolineras.resources.detail_trend_title
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

// ----------------------------------------------------------------- evolution

@Composable
internal fun PriceTrend(trend: TrendState, fuel: FuelType, onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.detail_trend_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                (trend as? TrendState.Data)?.points?.takeIf { it.size >= 2 }?.let { TrendChip(it) }
            }
            when (trend) {
                TrendState.Loading -> Box(Modifier.fillMaxWidth().height(140.dp), Alignment.Center) {
                    LoadingIndicator()
                }
                TrendState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.detail_trend_error),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
                }
                is TrendState.Data ->
                    if (trend.points.size >= 2) {
                        PriceChart(trend.points, fuel)
                    } else {
                        Text(
                            stringResource(Res.string.detail_trend_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
        }
    }
}

@Composable
private fun TrendChip(points: List<PricePoint>) {
    val diff = points.last().price - points.first().price
    val p = LocalPriceColors.current
    when {
        abs(diff) < PRICE_TOLERANCE -> Chip(stringResource(Res.string.detail_trend_stable))
        diff < 0 -> Chip(
            stringResource(Res.string.detail_price_delta, formatDecimal(-diff, THOUSANDTHS)),
            Icons.Filled.KeyboardArrowDown,
            p.cheapContainer,
            p.onCheapContainer
        )
        else -> Chip(
            stringResource(Res.string.detail_price_delta, formatDecimal(diff, THOUSANDTHS)),
            Icons.Filled.KeyboardArrowUp,
            p.expensiveContainer,
            p.onExpensiveContainer
        )
    }
}

/** Prices are shown to the thousandth, as the Ministry publishes them. */
private const val THOUSANDTHS = 3
