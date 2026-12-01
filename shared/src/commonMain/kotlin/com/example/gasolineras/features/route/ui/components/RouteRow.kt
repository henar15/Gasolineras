package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.PricePill
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.route.domain.RouteStation
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_gas_station
import com.example.gasolineras.resources.route_row_description_detour
import com.example.gasolineras.resources.route_row_description_km
import com.example.gasolineras.resources.route_row_detour
import com.example.gasolineras.resources.route_row_km
import com.example.gasolineras.resources.route_row_open_24h
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MINUTES_PER_DAY = 24 * 60
private const val CLOSING_SOON_MINUTES = 60

/** A station of the route: brand, locality, its km, the detour, whether it is open and its price. */
@Composable
fun RouteRow(
    item: RouteStation,
    fuel: FuelType,
    level: PriceLevel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val station = item.station
    val brandLabel = station.brandLabel.ifBlank { stringResource(Res.string.route_gas_station) }
    val locality = station.locality.titleFormat()
    val clock = LocalClock.current
    val now = remember(station.id, station.schedule) { clock.localNow() }
    val status = remember(station.id, station.schedule) { openingStatus(station.schedule, now) }
    val opening = status?.let { openingText(it, LocalFormatTexts.current) }
        ?: if (station.opens24h) stringResource(Res.string.route_row_open_24h) else null
    val dotColor = openingDotColor(status, station, now)
    val description = listOfNotNull(
        stringResource(Res.string.route_row_description_km, item.routeKm.roundToInt()),
        brandLabel,
        locality.takeIf { it.isNotBlank() },
        formatPrice(item.price, fuel),
        stringResource(Res.string.route_row_description_detour, formatDistance(item.detourKm)),
        opening
    ).joinToString(", ")
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .padding(horizontal = Spacing.card, vertical = Spacing.group)
                .clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.group)
        ) {
            BrandLogo(brandLabel = station.brandLabel, size = 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                Text(
                    text = brandLabel,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (locality.isNotBlank()) {
                    Text(
                        text = locality,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RouteChips(item, openingLabel = opening.takeIf { dotColor != null }, dotColor = dotColor)
            }
            PricePill(price = item.price, fuel = fuel, level = level)
        }
    }
}

@Composable
private fun RouteChips(item: RouteStation, openingLabel: String?, dotColor: Color?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        verticalArrangement = Arrangement.spacedBy(Spacing.tight),
        modifier = Modifier.padding(top = Spacing.tight)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Text(
                text = stringResource(Res.string.route_row_km, item.routeKm.roundToInt()),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = Spacing.item, vertical = Spacing.line)
            )
        }
        InfoChip {
            Text(
                text = stringResource(Res.string.route_row_detour, formatDistance(item.detourKm)),
                style = MaterialTheme.typography.labelSmall
            )
        }
        if (dotColor != null && openingLabel != null) {
            InfoChip {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                    Text(text = openingLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun InfoChip(content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(Modifier.padding(horizontal = Spacing.item, vertical = Spacing.line)) { content() }
    }
}

/** Green when it is open, amber when it closes within the hour, red when it is closed; null if unknown. */
@Composable
private fun openingDotColor(status: OpeningStatus?, station: Station, now: LocalDateTime): Color? {
    val colors = LocalPriceColors.current
    return when (status) {
        OpeningStatus.Open24h -> colors.cheap
        is OpeningStatus.Open -> {
            val diff = status.closesAtMinute - (now.hour * 60 + now.minute)
            val remaining = if (diff <= 0) diff + MINUTES_PER_DAY else diff
            if (remaining in 1..CLOSING_SOON_MINUTES) colors.notice else colors.cheap
        }
        is OpeningStatus.Closed -> colors.expensive
        null -> if (station.opens24h) colors.cheap else null
    }
}
