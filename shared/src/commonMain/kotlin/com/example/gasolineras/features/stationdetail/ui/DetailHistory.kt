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
import androidx.compose.material3.Icon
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
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.features.stationdetail.domain.TrendChange
import com.example.gasolineras.features.stationdetail.domain.TrendDirection
import com.example.gasolineras.features.stationdetail.domain.trendChange
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_retry
import com.example.gasolineras.resources.detail_trend_down
import com.example.gasolineras.resources.detail_trend_empty
import com.example.gasolineras.resources.detail_trend_error
import com.example.gasolineras.resources.detail_trend_stable
import com.example.gasolineras.resources.detail_trend_title
import com.example.gasolineras.resources.detail_trend_up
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
            }
            (trend as? TrendState.Data)?.points?.let(::trendChange)?.let { TrendSentence(it, fuel) }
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

/** A-22: what the price did over the 30 days, with its unit, instead of a bare amount on a chip. */
@Composable
private fun TrendSentence(change: TrendChange, fuel: FuelType) {
    val p = LocalPriceColors.current
    val amount = formatDecimal(change.amount, THOUSANDTHS)
    val unit = fuel.priceUnit.symbol
    val (text, icon, color) = when (change.direction) {
        TrendDirection.STABLE ->
            Triple(stringResource(Res.string.detail_trend_stable), null, MaterialTheme.colorScheme.onSurfaceVariant)
        TrendDirection.DOWN ->
            Triple(stringResource(Res.string.detail_trend_down, amount, unit), Icons.Filled.KeyboardArrowDown, p.cheap)
        TrendDirection.UP ->
            Triple(stringResource(Res.string.detail_trend_up, amount, unit), Icons.Filled.KeyboardArrowUp, p.expensive)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        icon?.let { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(20.dp)) }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

/** Prices are shown to the thousandth, as the Ministry publishes them. */
private const val THOUSANDTHS = 3
