package com.example.gasolineras.features.favorites.ui.components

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
import com.example.gasolineras.core.domain.Favorite
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.LocalPriceTypography
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.PriceTag
import com.example.gasolineras.core.ui.components.openingDotColor
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.favorites_alert_description
import com.example.gasolineras.resources.favorites_remove_description
import com.example.gasolineras.resources.opening_open_24h
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

/** A favorite with its price today, its opening state and its alert, plus the actions on it. */
@Composable
internal fun FavoriteRow(
    f: Favorite,
    station: Station?,
    alertsAvailable: Boolean,
    onClick: () -> Unit,
    onAlert: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    currentMinute: LocalDateTime = LocalClock.current.localNow()
) {
    val texts = LocalFormatTexts.current
    val status = remember(station?.id, station?.schedule, currentMinute) {
        station?.schedule?.let { openingStatus(it, currentMinute) }
    }
    val opens24h = station?.opens24h == true
    val open24hLabel = stringResource(Res.string.opening_open_24h)
    val openingLabel = status?.let { openingText(it, texts) } ?: if (opens24h) open24hLabel else null
    val dotColor = openingDotColor(status = status, opens24h = opens24h, now = currentMinute)
    val alertThreshold = f.threshold?.takeIf { alertsAvailable }
    val currentPrice = station?.prices?.get(f.fuel)
    val reachedAlert = currentPrice != null && f.threshold != null && currentPrice <= f.threshold

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(start = Spacing.card, top = Spacing.group, bottom = Spacing.tight, end = Spacing.item),
            verticalArrangement = Arrangement.spacedBy(Spacing.tight)
        ) {
            FavoriteHeader(f = f, currentPrice = currentPrice)
            FavoriteFooter(
                f = f,
                openingLabel = openingLabel.takeIf { dotColor != null },
                dotColor = dotColor,
                alertThreshold = alertThreshold,
                reachedAlert = reachedAlert,
                alertsAvailable = alertsAvailable,
                onAlert = onAlert,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun FavoriteHeader(f: Favorite, currentPrice: Double?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(end = Spacing.item),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.group)
    ) {
        BrandLogo(brandLabel = f.name, size = 36.dp)
        Box(Modifier.weight(1f)) { FavoriteTitle(f) }
        currentPrice?.let { price ->
            PriceTag(
                price = price,
                fuel = f.fuel,
                word = null,
                style = LocalPriceTypography.current.panelSmall
            )
        }
    }
}

@Composable
private fun FavoriteFooter(
    f: Favorite,
    openingLabel: String?,
    dotColor: Color?,
    alertThreshold: Double?,
    reachedAlert: Boolean,
    alertsAvailable: Boolean,
    onAlert: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item)
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
            verticalArrangement = Arrangement.spacedBy(Spacing.tight)
        ) {
            if (dotColor != null && openingLabel != null) OpeningBadge(openingLabel, dotColor)
            if (alertThreshold != null) AlertBadge(alertThreshold, f.fuel, reachedAlert)
        }
        RowActions(f, alertsAvailable, onAlert, onDelete)
    }
}

@Composable
private fun FavoriteTitle(f: Favorite) {
    val texts = LocalFormatTexts.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        Text(
            texts.favoriteName(f.name),
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 2,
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
private fun AlertBadge(threshold: Double, fuel: FuelType, reached: Boolean) {
    val priceColors = LocalPriceColors.current
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (reached) priceColors.cheapContainer else scheme.primaryContainer,
        contentColor = if (reached) priceColors.onCheapContainer else scheme.onPrimaryContainer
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
