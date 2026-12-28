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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.theme.LocalPriceTypography
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.PriceTag
import com.example.gasolineras.core.ui.components.openingDotColor
import com.example.gasolineras.core.ui.components.spoken
import com.example.gasolineras.core.ui.components.spokenPrice
import com.example.gasolineras.core.utils.formatDistance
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

/** A station of the route: brand, locality, its km, the detour, whether it is open and its price. */
@Composable
fun RouteRow(
    item: RouteStation,
    fuel: FuelType,
    level: PriceLevel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentMinute: LocalDateTime = LocalClock.current.localNow()
) {
    val station = item.station
    val brandLabel = station.brandLabel.ifBlank { stringResource(Res.string.route_gas_station) }
    val locality = station.locality.titleFormat()
    val status = remember(station.id, station.schedule, currentMinute) {
        openingStatus(station.schedule, currentMinute)
    }
    val opening = status?.let { openingText(it, LocalFormatTexts.current) }
        ?: if (station.opens24h) stringResource(Res.string.route_row_open_24h) else null
    val dotColor = openingDotColor(status = status, opens24h = station.opens24h, now = currentMinute)
    val word = level.toPriceWord()
    val description = routeRowDescription(item, brandLabel, locality, fuel, word, opening)
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow
    val localityColor = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier.fillMaxWidth().semantics { this.selected = selected }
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
                    brandLabel, style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (locality.isNotBlank()) {
                    Text(
                        text = locality,
                        style = MaterialTheme.typography.bodySmall,
                        color = localityColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RouteChips(item, openingLabel = opening.takeIf { dotColor != null }, dotColor = dotColor)
            }
            PriceTag(item.price, fuel, word = word, style = LocalPriceTypography.current.panelSmall)
        }
    }
}

@Composable
private fun routeRowDescription(
    item: RouteStation,
    brandLabel: String,
    locality: String,
    fuel: FuelType,
    word: PriceWord,
    opening: String?
): String = listOfNotNull(
    stringResource(Res.string.route_row_description_km, item.routeKm.roundToInt()),
    brandLabel,
    locality.takeIf { it.isNotBlank() },
    spokenPrice(item.price, fuel),
    word.spoken,
    stringResource(Res.string.route_row_description_detour, formatDistance(item.detourKm)),
    opening
).joinToString(", ")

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

private fun PriceLevel.toPriceWord(): PriceWord = when (this) {
    PriceLevel.CHEAP -> PriceWord.CHEAP
    PriceLevel.EXPENSIVE -> PriceWord.EXPENSIVE
    PriceLevel.NORMAL -> PriceWord.AVERAGE
}
