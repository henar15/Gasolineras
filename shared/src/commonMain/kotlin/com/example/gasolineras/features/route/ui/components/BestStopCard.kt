package com.example.gasolineras.features.route.ui.components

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.theme.LocalPriceTypography
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.PriceTag
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_best_detour
import com.example.gasolineras.resources.route_best_name
import com.example.gasolineras.resources.route_best_on_road
import com.example.gasolineras.resources.route_best_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Below this the station is on the road itself: no detour worth saying. */
private const val ON_ROAD_KM = 0.1

/** "Refuelling here comes out best": the stop with the lowest cost counting the detour, and its price as a panel. */
@Composable
fun BestStopCard(stop: RouteStation, fuel: FuelType, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(Spacing.card),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.card)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                Text(
                    stringResource(Res.string.route_best_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(Res.string.route_best_name, stationName(stop), stop.routeKm.roundToInt()),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (stop.detourKm < ON_ROAD_KM) {
                        stringResource(Res.string.route_best_on_road)
                    } else {
                        stringResource(Res.string.route_best_detour, formatDistance(stop.detourKm))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PriceTag(price = stop.price, fuel = fuel, word = null, style = LocalPriceTypography.current.panelLarge)
        }
    }
}
