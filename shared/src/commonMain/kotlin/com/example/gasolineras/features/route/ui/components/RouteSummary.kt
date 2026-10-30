package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.ComputedRoute
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_summary_line_hours
import com.example.gasolineras.resources.route_summary_line
import com.example.gasolineras.resources.route_summary_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MINUTES_PER_HOUR = 60

/** How many stations were found and the length and duration of the route. */
@Composable
fun RouteSummary(
    route: ComputedRoute,
    fuel: FuelType,
    stationCount: Int,
    detourKm: Double,
    modifier: Modifier = Modifier
) {
    val texts = LocalFormatTexts.current
    val hours = (route.minutes / MINUTES_PER_HOUR).toInt()
    val minutes = (route.minutes % MINUTES_PER_HOUR).roundToInt()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(Res.string.route_summary_title, stationCount, texts.fuelLabel(fuel)),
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
    }
}
