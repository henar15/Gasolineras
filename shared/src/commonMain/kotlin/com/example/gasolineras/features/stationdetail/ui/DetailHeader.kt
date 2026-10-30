package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.sharedItem
import com.example.gasolineras.core.theme.components.sharedLimits
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.stationdetail.domain.StationComparison
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.detail_close
import com.example.gasolineras.resources.detail_margin_left
import com.example.gasolineras.resources.detail_margin_right
import org.jetbrains.compose.resources.stringResource

// ------------------------------------------------------------------ header

/**
 * Logo, name and address on top (with the X on the right in the sheet, like Google Maps); below, the chips and the
 * price card. In the sheet it is the destination of the card container transform.
 */
@Composable
internal fun Header(
    station: Station,
    name: String,
    address: String,
    distance: Double?,
    fuel: FuelType,
    comparison: StationComparison,
    onClose: (() -> Unit)?
) {
    val clock = LocalClock.current
    val scope = LocalSheetAnimatedScope.current
    val locality = station.locality.titleFormat()
    val place = listOf(station.postalCode.trim(), locality).filter { it.isNotBlank() }.joinToString(" ")
    val directionLine = listOf(address, place).filter { it.isNotBlank() }.joinToString(" · ")
    val opening = remember(station.id) {
        openingStatus(station.schedule, clock.localNow())
    }

    Column(
        // Only in the sheet: in DetailScreen the whole screen is already the destination of "card-id".
        modifier = Modifier
            .fillMaxWidth()
            .sharedLimits("card-${station.id}", scope, MaterialTheme.shapes.medium),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeaderTitle(station, name, directionLine, onClose)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                opening?.let { OpeningChip(it) }
                distance?.let { Chip(formatDistance(it), Icons.Filled.Place) }
                when (station.margin) {
                    "D" -> Chip(stringResource(Res.string.detail_margin_right))
                    "I" -> Chip(stringResource(Res.string.detail_margin_left))
                }
            }
            PriceCard(
                fuel,
                comparison,
                Modifier
                    .widthIn(min = 120.dp, max = 168.dp)
                    .sharedLimits("precio-${station.id}", scope, MaterialTheme.shapes.large)
            )
        }
    }
}

/** Logo, name and address, with the X on the right in the sheet. */
@Composable
private fun HeaderTitle(station: Station, name: String, directionLine: String, onClose: (() -> Unit)?) {
    val scope = LocalSheetAnimatedScope.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BrandLogo(
            brandLabel = station.brandLabel,
            size = 44.dp,
            modifier = Modifier.sharedItem("logo-${station.id}", scope)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (directionLine.isNotBlank()) {
                Text(
                    directionLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onClose != null) {
            // It eats the button margin: the X stays aligned with the edge and with the name.
            IconButton(onClick = onClose, modifier = Modifier.offset(x = 8.dp, y = (-4).dp)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.detail_close))
            }
        }
    }
}

@Composable
private fun OpeningChip(state: OpeningStatus) {
    val p = LocalPriceColors.current
    val (background, text) = when (state) {
        is OpeningStatus.Closed -> p.expensiveContainer to p.onExpensiveContainer
        else -> p.cheapContainer to p.onCheapContainer
    }
    Chip(openingText(state), Icons.Filled.DateRange, background, text)
}

@Composable
internal fun Chip(
    text: String,
    icon: ImageVector? = null,
    background: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(shape = CircleShape, color = background, contentColor = content) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}
