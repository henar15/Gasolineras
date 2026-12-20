package com.example.gasolineras.features.explore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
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
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.LocalSheetAnimatedScope
import com.example.gasolineras.core.theme.components.SharedScope
import com.example.gasolineras.core.theme.components.navigationScope
import com.example.gasolineras.core.theme.components.sharedItem
import com.example.gasolineras.core.theme.components.sharedLimits
import com.example.gasolineras.core.ui.components.BrandLogo
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.PriceTag
import com.example.gasolineras.core.ui.components.spoken
import com.example.gasolineras.core.ui.components.spokenDistance
import com.example.gasolineras.core.ui.components.spokenPrice
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.formatDistance
import com.example.gasolineras.core.utils.formatEuros
import com.example.gasolineras.core.utils.localNow
import com.example.gasolineras.core.utils.openingText
import com.example.gasolineras.core.utils.shortOpeningText
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.features.explore.domain.RowLabels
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

/** Content alpha of a card that is closed right now. */
internal const val CLOSED_ALPHA = 0.6f

private const val MINUTES_PER_DAY = 24 * 60
private const val CLOSING_SOON_MINUTES = 60

/** Everything but the price is read in the headline's sentence, so the other slots are hidden from the reader. */
private val Hidden = Modifier.clearAndSetSemantics { }

/**
 * One station row. It is a segment of a segmented list: [segmentIndex] of [segmentCount] says where it sits in its
 * block (a group of tied prices, or the loose rows between groups and ads), which sets which corners are rounded.
 * [selected] marks the station shown in the other pane. [word] says where its price stands in the zone; [labels] says
 * which position labels are written on screen (the screen reader always hears them all).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StationCard(
    item: StationItem,
    fuel: FuelType,
    word: PriceWord?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentMinute: LocalDateTime = LocalClock.current.localNow(),
    tankLiters: Int = 0,
    selected: Boolean = false,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
    labels: RowLabels = RowLabels.ALL
) {
    val g = item.station
    val name = g.brandLabel.ifBlank { stringResource(Res.string.station_generic_name) }
    val address = remember(g.id) { g.address.trim().trimEnd(',').trim().titleFormat() }
    val locality = remember(g.id) { g.locality.titleFormat() }
    val opening = openingInfo(item, currentMinute)
    val cost = tankCost(item.price, tankLiters)
    val description = cardDescription(item, name, fuel, word, locality, opening, cost)

    // Inside the sheet, the scope of its AnimatedContent (card → detail header, with logo and price). Outside, the
    // navigation one: the whole card → DetailScreen.
    val sheetScope = LocalSheetAnimatedScope.current
    val scope = sheetScope ?: navigationScope()
    // Closed: the content is dimmed, not the price tag (the price can still be read).
    val contentAlpha = if (item.closed) CLOSED_ALPHA else 1f
    val shapes = ListItemDefaults.segmentedShapes(index = segmentIndex, count = segmentCount)

    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth().sharedLimits("card-${g.id}", scope, shapes.shape),
        // Top-aligned with 16 dp all round: the price tag sits as far from the top edge as from the end edge, and its
        // 12 dp corner is concentric with the 28 dp corner of the selected card (28 − 16).
        verticalAlignment = Alignment.Top,
        contentPadding = PaddingValues(Spacing.card),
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
                modifier = Hidden.alpha(contentAlpha).sharedItem("logo-${g.id}", sheetScope)
            )
        },
        trailingContent = { CardPrice(item, fuel, word, labels.shownWord(word), cost, selected, sheetScope) },
        supportingContent = {
            val place = if (locality.isNotBlank()) "$address · $locality" else address
            CardDetails(item, place, opening, contentAlpha, showNearest = labels.nearest)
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
private fun CardPrice(
    item: StationItem,
    fuel: FuelType,
    word: PriceWord?,
    shownWord: PriceWord?,
    cost: Double?,
    selected: Boolean,
    sheetScope: SharedScope?
) {
    Column(Hidden, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.tight)) {
        PriceTag(
            price = item.price,
            fuel = fuel,
            word = word,
            shownWord = shownWord,
            animate = selected,
            modifier = Modifier.sharedLimits("precio-${item.station.id}", sheetScope, MaterialTheme.shapes.small)
        )
        if (cost != null) {
            Text(
                stringResource(Res.string.card_fill, formatEuros(cost)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Address, and under it distance, opening and savings, which flow onto more lines with a large font. */
@Composable
private fun CardDetails(
    item: StationItem,
    address: String,
    opening: OpeningInfo,
    contentAlpha: Float,
    showNearest: Boolean
) {
    val savings = savingsText(item, showNearest)
    Column(Hidden.alpha(contentAlpha), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        Text(address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.group),
            verticalArrangement = Arrangement.spacedBy(Spacing.line)
        ) {
            item.distanceKm?.let { Detail(formatDistance(it)) }
            if (opening.short != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.item)
                ) {
                    if (opening.dot != null) Box(Modifier.size(6.dp).background(opening.dot, CircleShape))
                    Detail(opening.short)
                }
            }
            if (savings != null) {
                val saves = (item.savings ?: 0.0) > 0 && !item.isReference
                val neutral = MaterialTheme.colorScheme.onSurfaceVariant
                Detail(savings, if (saves) LocalPriceColors.current.cheap else neutral)
            }
        }
    }
}

@Composable
private fun Detail(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}

// ----------------------------------------------------------- derived texts

/** The opening line twice (long one for TalkBack, short one on screen) and the color of its dot. */
private class OpeningInfo(val spoken: String?, val short: String?, val dot: Color?)

@Composable
private fun openingInfo(item: StationItem, now: LocalDateTime): OpeningInfo {
    val texts = LocalFormatTexts.current
    val g = item.station
    val status = item.openingStatus ?: remember(g.id, g.schedule, now) { openingStatus(g.schedule, now) }
    val opens24h = status == null && g.opens24h
    return OpeningInfo(
        spoken = status?.let { openingText(it, texts) }
            ?: if (opens24h) stringResource(Res.string.opening_open_24h) else null,
        short = status?.let { shortOpeningText(it, texts) } ?: if (opens24h) texts.hours24 else null,
        dot = openingDotColor(item.closed, status, opens24h, now)
    )
}

@Composable
private fun openingDotColor(closed: Boolean, status: OpeningStatus?, opens24h: Boolean, now: LocalDateTime): Color? {
    val colors = LocalPriceColors.current
    return when {
        closed -> colors.expensive
        status is OpeningStatus.Open -> if (closesSoon(status, now)) colors.notice else colors.cheap
        status == OpeningStatus.Open24h || opens24h -> colors.cheap
        status is OpeningStatus.Closed -> colors.expensive
        else -> null
    }
}

private fun closesSoon(status: OpeningStatus.Open, now: LocalDateTime): Boolean {
    val diff = status.closesAtMinute - (now.hour * 60 + now.minute)
    val remaining = if (diff <= 0) diff + MINUTES_PER_DAY else diff
    return remaining in 1..CLOSING_SOON_MINUTES
}

/**
 * What the row says about the saving against the nearest open one (the reference); null if it is not worth it. The
 * reference says "nearest" unless [showNearest] is off (by distance it is already the first row).
 */
@Composable
private fun savingsText(item: StationItem, showNearest: Boolean): String? {
    val savings = item.savings
    return when {
        item.isReference -> if (showNearest) stringResource(Res.string.card_nearest) else null
        savings == null -> null
        savings > 0 -> stringResource(Res.string.card_savings, formatDecimal(savings, 2))
        savings < 0 -> "+${formatDecimal(-savings, 2)} €"
        else -> null
    }
}

@Composable
private fun spokenSavings(item: StationItem): String? {
    val savings = item.savings
    return when {
        item.isReference -> stringResource(Res.string.card_spoken_nearest)
        savings == null -> null
        savings > 0 -> stringResource(Res.string.card_spoken_savings, formatDecimal(savings, 2))
        savings < 0 -> stringResource(Res.string.card_spoken_extra, formatDecimal(-savings, 2))
        else -> null
    }
}

/** The whole row as one sentence for a screen reader. */
@Composable
private fun cardDescription(
    item: StationItem,
    name: String,
    fuel: FuelType,
    word: PriceWord?,
    locality: String,
    opening: OpeningInfo,
    cost: Double?
): String = listOfNotNull(
    name,
    spokenPrice(item.price, fuel),
    word?.spoken,
    item.distanceKm?.let { stringResource(Res.string.card_spoken_distance, spokenDistance(it)) },
    locality.ifBlank { null },
    opening.spoken,
    if (item.closed) stringResource(Res.string.card_spoken_closed) else null,
    spokenSavings(item),
    cost?.let { stringResource(Res.string.card_spoken_fill, formatDecimal(it, 0)) }
).joinToString(", ")
