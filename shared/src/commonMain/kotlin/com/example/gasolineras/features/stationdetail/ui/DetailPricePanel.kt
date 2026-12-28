package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.ProvincialAverage
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.ZonePosition
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.LocalPriceTypography
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.FuelFamilyShape
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.PriceTag
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.stationdetail.domain.PRICE_TOLERANCE
import com.example.gasolineras.features.stationdetail.domain.ScopeLine
import com.example.gasolineras.features.stationdetail.domain.StationComparison
import com.example.gasolineras.features.stationdetail.domain.provinceLine
import com.example.gasolineras.features.stationdetail.domain.scopeLine
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.detail_average_above
import com.example.gasolineras.resources.detail_average_below
import com.example.gasolineras.resources.detail_average_info
import com.example.gasolineras.resources.detail_average_same
import com.example.gasolineras.resources.detail_cheaper_no_distance
import com.example.gasolineras.resources.detail_cheaper_unit_no_distance
import com.example.gasolineras.resources.detail_cheaper_unit_with_distance
import com.example.gasolineras.resources.detail_cheaper_with_distance
import com.example.gasolineras.resources.detail_price_unavailable
import com.example.gasolineras.resources.detail_scope_nearby_cheapest
import com.example.gasolineras.resources.detail_scope_nearby_rank
import com.example.gasolineras.resources.detail_scope_nearby_tied
import com.example.gasolineras.resources.detail_scope_province_cheapest
import com.example.gasolineras.resources.detail_scope_province_rank
import com.example.gasolineras.resources.detail_see
import com.example.gasolineras.resources.station_other_name
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource

// --------------------------------------------------------------- comparison

/**
 * The big price of the detail: the family's price panel, and beside it the fuel and where the price stands, with each
 * scope written out ("the cheapest of the 208 nearby", "66th of 856 in the province") so the two are never mixed.
 */
@Composable
internal fun DetailPricePanel(
    fuel: FuelType,
    comparison: StationComparison,
    nearby: ZonePosition?,
    modifier: Modifier = Modifier,
    priceModifier: Modifier = Modifier
) {
    val texts = LocalFormatTexts.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.block),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val price = comparison.price
        if (price == null) {
            Text(stringResource(Res.string.detail_price_unavailable), style = MaterialTheme.typography.titleSmall)
        } else {
            PriceTag(
                price = price,
                fuel = fuel,
                word = nearby?.word,
                style = LocalPriceTypography.current.panelLarge,
                animate = true,
                modifier = priceModifier
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.tight)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.item)
            ) {
                FuelFamilyShape(fuel.family, 16.dp)
                Text(texts.fuelLabel(fuel), style = MaterialTheme.typography.titleSmall, maxLines = 2)
            }
            nearby?.let { ScopeText(nearbyText(scopeLine(it))) }
            provinceLine(comparison.rank, comparison.total)?.let { ScopeText(provinceText(it)) }
        }
    }
}

@Composable
private fun ScopeText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun nearbyText(line: ScopeLine): String = when (line) {
    is ScopeLine.Cheapest -> stringResource(Res.string.detail_scope_nearby_cheapest, line.total)
    is ScopeLine.TiedCheapest -> stringResource(Res.string.detail_scope_nearby_tied, line.others, line.total)
    is ScopeLine.Ranked -> stringResource(Res.string.detail_scope_nearby_rank, line.rank, line.total)
}

/** The province shares its rank on ties, so it is never [ScopeLine.TiedCheapest]; it reads as the cheapest. */
@Composable
private fun provinceText(line: ScopeLine): String = when (line) {
    is ScopeLine.Cheapest -> stringResource(Res.string.detail_scope_province_cheapest, line.total)
    is ScopeLine.TiedCheapest -> stringResource(Res.string.detail_scope_province_cheapest, line.total)
    is ScopeLine.Ranked -> stringResource(Res.string.detail_scope_province_rank, line.rank, line.total)
}

/**
 * "Another station is cheaper": the gap in the fuel's own unit and, only for fuels sold by the liter, what it saves on a
 * fill-up (a fuel priced by the kilo has no tank in liters).
 */
@Composable
private fun cheaperText(name: String, distance: String?, diff: Double, fuel: FuelType, fillLiters: Int): String {
    val gap = formatDecimal(diff, 3)
    val unit = fuel.priceUnit.symbol
    val perFill = formatDecimal(diff * fillLiters, 2)
    return when {
        fillLiters <= 0 && distance != null ->
            stringResource(Res.string.detail_cheaper_unit_with_distance, name, distance, gap, unit)
        fillLiters <= 0 -> stringResource(Res.string.detail_cheaper_unit_no_distance, name, gap, unit)
        distance != null ->
            stringResource(Res.string.detail_cheaper_with_distance, name, distance, gap, unit, perFill, fillLiters)
        else -> stringResource(Res.string.detail_cheaper_no_distance, name, gap, unit, perFill, fillLiters)
    }
}

@Composable
internal fun ComparisonLine(
    station: Station,
    c: StationComparison,
    average: ProvincialAverage?,
    fuel: FuelType,
    fillLiters: Int,
    onStationClick: (String) -> Unit
) {
    val price = c.price ?: return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        val cheapest = c.cheapest
        if (cheapest != null && cheapest.station.id != station.id) {
            val diff = price - cheapest.price
            val name = cheapest.station.brandLabel.ifBlank { stringResource(Res.string.station_other_name) }
            val distance = cheapest.distanceKm?.let { formatDistance(it) }
            val text = cheaperText(name, distance, diff, fuel, fillLiters)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onStationClick(cheapest.station.id) }) {
                    Text(stringResource(Res.string.detail_see))
                }
            }
        }
        if (average != null) {
            val diff = price - average.average
            val province = station.province.titleFormat()
            val p = LocalPriceColors.current
            val (text, color) = when {
                abs(diff) < PRICE_TOLERANCE ->
                    stringResource(Res.string.detail_average_same, province) to MaterialTheme.colorScheme.onSurface
                diff < 0 ->
                    stringResource(Res.string.detail_average_below, formatPrice(-diff, fuel), province) to p.cheap
                else ->
                    stringResource(Res.string.detail_average_above, formatPrice(diff, fuel), province) to p.expensive
            }
            Text(text, style = MaterialTheme.typography.labelLarge, color = color)
            Text(
                stringResource(Res.string.detail_average_info, formatPrice(average.average, fuel), average.samples),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Prices are shown to the thousandth, as the Ministry publishes them. */
internal const val THOUSANDTHS = 3
