package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_gas_station
import com.example.gasolineras.resources.route_summary_cheapest
import com.example.gasolineras.resources.route_summary_line_hours
import com.example.gasolineras.resources.route_summary_line
import com.example.gasolineras.resources.route_summary_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MINUTES_PER_HOUR = 60

/** How many stations were found, the length and duration of the route, and the cheapest one. */
@Composable
fun RouteSummary(
    route: ComputedRoute,
    fuel: FuelType,
    stationCount: Int,
    detourKm: Double,
    cheapest: RouteStation?,
    onStationClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hours = (route.minutes / MINUTES_PER_HOUR).toInt()
    val minutes = (route.minutes % MINUTES_PER_HOUR).roundToInt()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(Res.string.route_summary_title, stationCount, fuel.label),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = if (hours > 0) {
                stringResource(
                    Res.string.route_summary_line_hours,
                    route.km.roundToInt(),
                    hours,
                    minutes,
                    detourKm.roundToInt()
                )
            } else {
                stringResource(Res.string.route_summary_line, route.km.roundToInt(), minutes, detourKm.roundToInt())
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        cheapest?.let { station ->
            Text(
                text = stringResource(
                    Res.string.route_summary_cheapest,
                    station.station.brandLabel.ifBlank { stringResource(Res.string.route_gas_station) },
                    station.routeKm.roundToInt(),
                    formatPrice(station.price, fuel)
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onStationClick(station.station.id) }
            )
        }
    }
}
