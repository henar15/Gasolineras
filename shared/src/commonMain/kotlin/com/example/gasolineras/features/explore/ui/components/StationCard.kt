package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.OpeningStatus
import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.domain.StationItem
import com.example.gasolineras.core.domain.openingStatus
import com.example.gasolineras.core.domain.tankCost
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.navigationScope
import com.example.gasolineras.core.theme.components.sharedItem
import com.example.gasolineras.core.theme.components.sharedLimits
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.PriceTag
import com.example.gasolineras.core.ui.components.spokenDistance
import com.example.gasolineras.core.ui.components.spokenPrice
import com.example.gasolineras.core.ui.components.spoken
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatEuros
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.shortOpeningText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.card_fill
import com.example.gasolineras.resources.card_nearest
import com.example.gasolineras.resources.card_savings
import com.example.gasolineras.resources.card_spoken_closed
import com.example.gasolineras.resources.card_spoken_distance
import com.example.gasolineras.resources.card_spoken_extra
import com.example.gasolineras.resources.card_spoken_fill
import com.example.gasolineras.resources.card_spoken_nearest
import com.example.gasolineras.resources.card_spoken_savings
import com.example.gasolineras.resources.opening_open_24h
import com.example.gasolineras.resources.station_generic_name
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

// --------------------------------------------------------------- card

/**
 * One station row. It is a segment of a segmented list: [segmentIndex] of [segmentCount] says where it sits in its
 * block (a group of tied prices, or the loose rows between groups and ads), which sets which corners are rounded.
 * [selected] marks the station shown in the other pane. [word] says where its price stands in the zone.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StationCard(
    item: StationItem,
    fuel: FuelType,
    word: PriceWord?,
    currentMinute: LocalDateTime = LocalClock.current.localNow(),
    tankLiters: Int = 0,
    selected: Boolean = false,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = item.station
    val name = g.brandLabel.ifBlank { stringResource(Res.string.station_generic_name) }
    val address = remember(g.id) { g.address.trim().trimEnd(',').trim().titleFormat() }
    val locality = remember(g.id) { g.locality.titleFormat() }

    val currentOpeningStatus = remember(g.id, g.schedule, currentMinute) {
        openingStatus(g.schedule, currentMinute)
    }
    // Long one for TalkBack; the short one is shown on screen.
    val spokenOpening = currentOpeningStatus?.let { openingText(it) }
        ?: if (g.opens24h) stringResource(Res.string.opening_open_24h) else null
    val opening = currentOpeningStatus?.let { shortOpeningText(it) } ?: if (g.opens24h) "24 h" else null

    val cost = tankCost(item.price, tankLiters)
    // Against the nearest open one (the reference); null if it does not reach the threshold.
    val savings = item.savings
    val savingsText = when {
        item.isReference -> stringResource(Res.string.card_nearest)
        savings == null -> null
        savings > 0 -> stringResource(Res.string.card_savings, formatDecimal(savings, 2))
        savings < 0 -> "+${formatDecimal(-savings, 2)} €"
        else -> null
    }

    val description = buildList {
        add(name)
        add(spokenPrice(item.price, fuel))
        word?.spoken?.let(::add)
        item.distanceKm?.let { add(stringResource(Res.string.card_spoken_distance, spokenDistance(it))) }
        if (locality.isNotBlank()) add(locality)
        spokenOpening?.let(::add)
        if (item.closed) add(stringResource(Res.string.card_spoken_closed))
        when {
            item.isReference -> add(stringResource(Res.string.card_spoken_nearest))
            savings == null -> Unit
            savings > 0 -> add(stringResource(Res.string.card_spoken_savings, formatDecimal(savings, 2)))
            savings < 0 -> add(stringResource(Res.string.card_spoken_extra, formatDecimal(-savings, 2)))
        }
        cost?.let { add(stringResource(Res.string.card_spoken_fill, formatDecimal(it, 0))) }
    }.joinToString(", ")

    val priceColors = LocalPriceColors.current
    val dotColor = if (item.closed) priceColors.expensive else when (currentOpeningStatus) {
        OpeningStatus.Open24h -> priceColors.cheap
        is OpeningStatus.Open -> {
            val nowMinute = currentMinute.hour * 60 + currentMinute.minute
            val diff = currentOpeningStatus.closesAtMinute - nowMinute
            val remainingMinutes = if (diff <= 0) diff + 24 * 60 else diff
            if (remainingMinutes in 1..60) {
                priceColors.notice
            } else {
                priceColors.cheap
            }
        }
        is OpeningStatus.Closed -> priceColors.expensive
        null -> if (g.opens24h) priceColors.cheap else null
    }

    // Inside the sheet, the scope of its AnimatedContent (card → detail header, with logo and price). Outside, the
    // navigation one: the whole card → DetailScreen.
    val sheetScope = LocalSheetAnimatedScope.current
    val scope = sheetScope ?: navigationScope()

    // Closed: the content is dimmed, not the price tag (the price can still be read).
    val contentAlpha = if (item.closed) CLOSED_ALPHA else 1f
    val shapes = ListItemDefaults.segmentedShapes(index = segmentIndex, count = segmentCount)
    // The row is read as one sentence: the headline carries it and the other slots are hidden from the reader.
    val hidden = Modifier.clearAndSetSemantics { }

    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth().sharedLimits("card-${g.id}", scope, shapes.shape),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        leadingContent = {
            BrandLogo(
                brandLabel = g.brandLabel,
                size = 36.dp,
                modifier = hidden.alpha(contentAlpha).sharedItem("logo-${g.id}", sheetScope)
            )
        },
        trailingContent = {
            Column(
                modifier = hidden,
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PriceTag(
                    price = item.price,
                    fuel = fuel,
                    word = word,
                    animate = selected,
                    modifier = Modifier.sharedLimits("precio-${g.id}", sheetScope, MaterialTheme.shapes.small)
                )
                if (cost != null) {
                    Text(
                        stringResource(Res.string.card_fill, formatEuros(cost)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        supportingContent = {
            Column(hidden.alpha(contentAlpha), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (locality.isNotBlank()) "$address · $locality" else address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Distance, opening and savings flow onto more lines when the font is large instead of being cut.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item.distanceKm?.let { Detail(formatDistance(it)) }
                    if (opening != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (dotColor != null) Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                            Detail(opening)
                        }
                    }
                    if (savingsText != null) {
                        val savingsColor = if (savings != null && savings > 0 && !item.isReference) {
                            priceColors.cheap
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Detail(savingsText, savingsColor)
                    }
                }
            }
        }
    ) {
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.alpha(contentAlpha).clearAndSetSemantics { contentDescription = description }
        )
    }
}

@Composable
private fun Detail(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}

/** Content alpha of a card that is closed right now. */
internal const val CLOSED_ALPHA = 0.6f
