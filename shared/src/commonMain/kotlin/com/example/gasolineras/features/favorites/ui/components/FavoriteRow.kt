package com.example.gasolineras.features.favorites.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.PriceColors
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.PricePill
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.favorites_alert_description
import com.example.gasolineras.resources.favorites_remove_description
import com.example.gasolineras.resources.opening_open_24h
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_DAY = 24 * 60
private const val CLOSING_SOON_MINUTES = 60

/** A favorite with its price today, its opening state and its alert, plus the actions on it. */
@Composable
internal fun FavoriteRow(
    f: Favorite,
    station: Station?,
    alertsAvailable: Boolean,
    onClick: () -> Unit,
    onAlert: () -> Unit,
    onDelete: () -> Unit
) {
    val texts = LocalFormatTexts.current
    val clock = LocalClock.current
    val now = remember(station?.id, station?.schedule) { clock.localNow() }
    val status = remember(station?.id, station?.schedule) { station?.schedule?.let { openingStatus(it, now) } }
    val opens24h = station?.opens24h == true
    val open24hLabel = stringResource(Res.string.opening_open_24h)
    val openingLabel = status?.let { openingText(it, texts) } ?: if (opens24h) open24hLabel else null
    val dotColor = openingDotColor(status, now, opens24h, LocalPriceColors.current)
    val alertThreshold = f.threshold?.takeIf { alertsAvailable }

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            Modifier.padding(start = Spacing.card, top = Spacing.group, bottom = Spacing.group, end = Spacing.tight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.group)
        ) {
            BrandLogo(brandLabel = f.name, size = 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
                FavoriteTitle(f)
                if ((dotColor != null && openingLabel != null) || alertThreshold != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                        verticalArrangement = Arrangement.spacedBy(Spacing.tight),
                        modifier = Modifier.padding(top = Spacing.tight)
                    ) {
                        if (dotColor != null && openingLabel != null) OpeningBadge(openingLabel, dotColor)
                        if (alertThreshold != null) AlertBadge(alertThreshold, f.fuel)
                    }
                }
            }
            station?.prices?.get(f.fuel)?.let { price ->
                val reachedAlert = f.threshold != null && price <= f.threshold
                val level = if (reachedAlert) PriceLevel.CHEAP else PriceLevel.NORMAL
                PricePill(price = price, fuel = f.fuel, level = level)
            }
            RowActions(f, alertsAvailable, onAlert, onDelete)
        }
    }
}

@Composable
private fun FavoriteTitle(f: Favorite) {
    val texts = LocalFormatTexts.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        Text(
            texts.favoriteName(f.name),
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "${f.locality.titleFormat()} · ${texts.fuelLabel(f.fuel)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Green while it stays open, amber in the last hour, red when closed; null when nothing is known. */
private fun openingDotColor(
    status: OpeningStatus?,
    now: LocalDateTime,
    opens24h: Boolean,
    colors: PriceColors
): Color? = when (status) {
    OpeningStatus.Open24h -> colors.cheap
    is OpeningStatus.Open -> {
        val difference = status.closesAtMinute - (now.hour * 60 + now.minute)
        val remaining = if (difference <= 0) difference + MINUTES_PER_DAY else difference
        if (remaining in 1..CLOSING_SOON_MINUTES) colors.notice else colors.cheap
    }
    is OpeningStatus.Closed -> colors.expensive
    null -> if (opens24h) colors.cheap else null
}

@Composable
private fun OpeningBadge(label: String, dotColor: Color) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Spacing.item, vertical = Spacing.line),
            horizontalArrangement = Arrangement.spacedBy(Spacing.tight)
        ) {
            Box(modifier = Modifier.size(6.dp).background(dotColor, CircleShape))
            Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun AlertBadge(threshold: Double, fuel: FuelType) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Spacing.item, vertical = Spacing.line),
            horizontalArrangement = Arrangement.spacedBy(Spacing.tight)
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(12.dp))
            Text(
                text = "< ${formatPrice(threshold, fuel)}",
                style = MaterialTheme.typography.labelSmallEmphasized
            )
        }
    }
}

@Composable
private fun RowActions(f: Favorite, alertsAvailable: Boolean, onAlert: () -> Unit, onDelete: () -> Unit) {
    val texts = LocalFormatTexts.current
    Row {
        if (alertsAvailable) {
            val colors = MaterialTheme.colorScheme
            val tint = if (f.threshold != null) colors.primary else colors.onSurfaceVariant
            IconButton(onClick = onAlert, modifier = Modifier.size(Spacing.touchTarget)) {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = stringResource(
                        Res.string.favorites_alert_description,
                        texts.favoriteName(f.name)
                    ),
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(Spacing.touchTarget)) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = stringResource(
                    Res.string.favorites_remove_description,
                    texts.favoriteName(f.name)
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
