package com.example.gasolineras.features.lpg.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.features.lpg.domain.RefuelOption
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.lpg_card_best
import com.example.gasolineras.resources.lpg_card_best_distance
import com.example.gasolineras.resources.lpg_card_nearest
import com.example.gasolineras.resources.lpg_card_nearest_distance
import com.example.gasolineras.resources.lpg_card_per_100
import com.example.gasolineras.resources.lpg_card_price_line
import com.example.gasolineras.resources.lpg_euros
import com.example.gasolineras.resources.lpg_gas_station
import org.jetbrains.compose.resources.stringResource

/** The cost per 100 km of one way of driving, with its best station and the nearest one if it is another. */
@Composable
fun LpgFuelCard(
    title: String,
    fuel: FuelType,
    best: RefuelOption,
    nearest: RefuelOption?,
    cost100: Double,
    consumption: String,
    wins: Boolean,
    onStationClick: (String, FuelType) -> Unit,
    modifier: Modifier = Modifier
) {
    val prices = LocalPriceColors.current
    Surface(
        color = if (wins) prices.cheapContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (wins) prices.onCheapContainer else MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(
                text = stringResource(Res.string.lpg_euros, formatDecimal(cost100, 2)),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(stringResource(Res.string.lpg_card_per_100), style = MaterialTheme.typography.labelSmall)
            Text(
                text = stringResource(Res.string.lpg_card_price_line, formatPrice(best.price, fuel), consumption),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = bestLabel(best),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clickable { onStationClick(best.station.id, fuel) }
            )
            if (nearest != null && nearest.station.id != best.station.id) {
                Text(
                    text = nearestLabel(nearest),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clickable { onStationClick(nearest.station.id, fuel) }
                )
            }
        }
    }
}

@Composable
private fun bestLabel(option: RefuelOption): String {
    val name = option.station.brandLabel.ifBlank { stringResource(Res.string.lpg_gas_station) }
    return option.distanceKm?.let { stringResource(Res.string.lpg_card_best_distance, name, formatDistance(it)) }
        ?: stringResource(Res.string.lpg_card_best, name)
}

@Composable
private fun nearestLabel(option: RefuelOption): String {
    val name = option.station.brandLabel.ifBlank { stringResource(Res.string.lpg_gas_station) }
    val price = formatDecimal(option.price, 3)
    return option.distanceKm?.let {
        stringResource(Res.string.lpg_card_nearest_distance, name, formatDistance(it), price)
    } ?: stringResource(Res.string.lpg_card_nearest, name, price)
}
