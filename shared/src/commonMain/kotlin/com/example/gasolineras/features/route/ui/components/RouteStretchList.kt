package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.features.route.domain.RouteStretch
import kotlinx.datetime.LocalDateTime
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_stretch_cheap
import com.example.gasolineras.resources.route_stretch_expensive
import com.example.gasolineras.resources.route_stretch_from
import com.example.gasolineras.resources.route_stretch_gap
import com.example.gasolineras.resources.route_stretch_normal
import com.example.gasolineras.resources.route_stretch_priced
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * The stations of the route hanging from a strip on the left painted with the level of each stretch; the heading of
 * each stretch says the same in words ("cheap stretch"), so the level never rests on color alone.
 */
fun LazyListScope.routeStretchItems(
    entries: List<RouteListEntry>,
    fuel: FuelType,
    selectedId: String?,
    currentMinute: LocalDateTime,
    onStationClick: (String) -> Unit
) {
    items(entries, key = { it.key }) { entry ->
        when (entry) {
            is RouteListEntry.Heading ->
                OnStrip(stripColor(entry.stretch.level)) { StretchHeading(entry.stretch, fuel) }
            is RouteListEntry.Stop -> OnStrip(stripColor(entry.level)) {
                RouteRow(
                    item = entry.station,
                    fuel = fuel,
                    level = entry.level,
                    selected = entry.station.station.id == selectedId,
                    currentMinute = currentMinute,
                    onClick = { onStationClick(entry.station.station.id) },
                    modifier = Modifier.padding(vertical = Spacing.tight)
                )
            }
            is RouteListEntry.Gap ->
                OnStrip(MaterialTheme.colorScheme.surfaceVariant) { GapHeading(entry.stretch, fuel) }
        }
    }
}

@Composable
private fun OnStrip(color: Color, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.group)
    ) {
        Box(Modifier.width(STRIP_WIDTH).fillMaxHeight().background(color))
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun stripColor(level: PriceLevel): Color {
    val p = LocalPriceColors.current
    return when (level) {
        PriceLevel.CHEAP -> p.cheapContainer
        PriceLevel.NORMAL -> MaterialTheme.colorScheme.surfaceContainerHighest
        PriceLevel.EXPENSIVE -> p.expensiveContainer
    }
}

@Composable
private fun StretchHeading(stretch: RouteStretch.Priced, fuel: FuelType) {
    val name = stringResource(
        when (stretch.level) {
            PriceLevel.CHEAP -> Res.string.route_stretch_cheap
            PriceLevel.NORMAL -> Res.string.route_stretch_normal
            PriceLevel.EXPENSIVE -> Res.string.route_stretch_expensive
        }
    )
    Row(
        Modifier.padding(top = Spacing.block, bottom = Spacing.tight).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item)
    ) {
        Text(
            stringResource(
                Res.string.route_stretch_priced,
                stretch.fromKm.roundToInt(),
                stretch.toKm.roundToInt(),
                name
            ),
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            stringResource(Res.string.route_stretch_from, formatPrice(stretch.fromPrice, fuel)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GapHeading(stretch: RouteStretch.NoStation, fuel: FuelType) {
    val texts = LocalFormatTexts.current
    Text(
        stringResource(
            Res.string.route_stretch_gap,
            stretch.fromKm.roundToInt(),
            stretch.toKm.roundToInt(),
            stretch.km.roundToInt(),
            texts.fuelLabel(fuel)
        ),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = Spacing.group).semantics { heading() }
    )
}

private val STRIP_WIDTH = 8.dp
