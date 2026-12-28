package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.route.domain.LpgShortfall
import com.example.gasolineras.features.route.domain.RangeReport
import com.example.gasolineras.features.route.domain.RangeUnknown
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_gas_station
import com.example.gasolineras.resources.route_range_danger
import com.example.gasolineras.resources.route_range_first_last
import com.example.gasolineras.resources.route_range_gaps_title
import com.example.gasolineras.resources.route_range_longest
import com.example.gasolineras.resources.route_range_longest_from
import com.example.gasolineras.resources.route_range_lpg_gasoline
import com.example.gasolineras.resources.route_range_lpg_only
import com.example.gasolineras.resources.route_range_lpg_title
import com.example.gasolineras.resources.route_range_no_consumption
import com.example.gasolineras.resources.route_range_none
import com.example.gasolineras.resources.route_range_ok
import com.example.gasolineras.resources.route_range_sold_by_kilo
import com.example.gasolineras.resources.route_range_unknown
import com.example.gasolineras.resources.route_station_with_locality
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Legs without stations of the fuel against the car's range. A warning is shown with margin: arriving on reserve is
 * not enough.
 */
@Composable
fun RangeSection(report: RangeReport, totalKm: Double, modifier: Modifier = Modifier) {
    val warning = report.warning
    val (background, text) = if (warning) {
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(modifier = modifier, color = background, contentColor = text, shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.card),
            verticalArrangement = Arrangement.spacedBy(Spacing.item)
        ) {
            RangeTitle(report)
            if (report.noStationAtAll) {
                Text(
                    text = stringResource(Res.string.route_range_none, totalKm.roundToInt()),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                RangeDetails(report)
            }
        }
    }
}

@Composable
private fun RangeTitle(report: RangeReport) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (report.warning) {
            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.item))
        }
        val title = if (report.lpgOnlyRangeKm != null) {
            Res.string.route_range_lpg_title
        } else {
            Res.string.route_range_gaps_title
        }
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
private fun RangeDetails(report: RangeReport) {
    val longest = report.longest
    val from = longest.from
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
        Text(
            text = if (from != null) {
                stringResource(
                    Res.string.route_range_longest_from,
                    longest.km.roundToInt(),
                    stationName(from),
                    from.routeKm.roundToInt()
                )
            } else {
                stringResource(Res.string.route_range_longest, longest.km.roundToInt())
            },
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = stringResource(
                Res.string.route_range_first_last,
                report.firstLeg.km.roundToInt(),
                report.lastLeg.km.roundToInt()
            ),
            style = MaterialTheme.typography.bodySmall
        )
        RangeVerdict(report)
        report.lpgOnlyRangeKm?.let {
            Text(
                text = stringResource(Res.string.route_range_lpg_only, it.roundToInt()),
                style = MaterialTheme.typography.bodySmall
            )
        }
        report.lpgShortfall?.let { LpgShortfallText(it) }
    }
}

@Composable
private fun RangeVerdict(report: RangeReport) {
    val range = report.drivingRangeKm.roundToInt()
    val unknown = report.unknown
    when {
        unknown != null ->
            Text(stringResource(unknownText(unknown)), style = MaterialTheme.typography.bodySmall)
        report.dangerous.isEmpty() ->
            Text(stringResource(Res.string.route_range_ok, range), style = MaterialTheme.typography.bodySmall)
        else -> report.dangerous.forEach { leg ->
            val from = leg.from
            Text(
                text = stringResource(
                    Res.string.route_range_danger,
                    leg.km.roundToInt(),
                    from?.let { stationName(it) }.orEmpty(),
                    from?.routeKm?.roundToInt() ?: 0,
                    range
                ),
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

/** "Between X and Y there is no LPG for 600 km: filling up at the first, about 173 km will be on gasoline." */
@Composable
private fun LpgShortfallText(shortfall: LpgShortfall) {
    val from = shortfall.gap.from ?: return
    val until = shortfall.gap.until ?: return
    Text(
        text = stringResource(
            Res.string.route_range_lpg_gasoline,
            stationName(from),
            stationName(until),
            shortfall.gap.km.roundToInt(),
            shortfall.gasolineKm.roundToInt()
        ),
        style = MaterialTheme.typography.bodySmall
    )
}

/** "Repsol (Toledo)" or just "Repsol" when the locality is unknown. */
@Composable
fun stationName(station: RouteStation): String {
    val brand = station.station.brandLabel.ifBlank { stringResource(Res.string.route_gas_station) }
    val locality = station.station.locality.titleFormat()
    return if (locality.isBlank()) brand else stringResource(Res.string.route_station_with_locality, brand, locality)
}

private fun unknownText(reason: RangeUnknown): StringResource = when (reason) {
    RangeUnknown.NO_LPG_ON_CAR -> Res.string.route_range_unknown
    RangeUnknown.SOLD_BY_KILO -> Res.string.route_range_sold_by_kilo
    RangeUnknown.NO_CONSUMPTION -> Res.string.route_range_no_consumption
}
