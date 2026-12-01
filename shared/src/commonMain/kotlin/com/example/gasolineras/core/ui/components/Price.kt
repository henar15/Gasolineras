package com.example.gasolineras.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.PriceWord
import com.example.gasolineras.core.platform.rememberReduceMotion
import com.example.gasolineras.core.theme.LocalFuelFamilyColors
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.theme.LocalPriceTypography
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.asPrice
import com.example.gasolineras.core.theme.familyBrush
import com.example.gasolineras.core.domain.family
import com.example.gasolineras.core.utils.PriceParts
import com.example.gasolineras.core.utils.priceParts
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.price_level_cheap
import com.example.gasolineras.resources.price_level_expensive
import com.example.gasolineras.resources.price_word_cheap
import com.example.gasolineras.resources.price_word_cheapest
import com.example.gasolineras.resources.price_word_expensive
import com.example.gasolineras.resources.price_word_spoken_cheapest
import org.jetbrains.compose.resources.stringResource

/** What a screen reader says about the price level. */
val PriceLevel.spoken: String?
    @Composable
    get() = when (this) {
        PriceLevel.CHEAP -> stringResource(Res.string.price_level_cheap)
        PriceLevel.NORMAL -> null
        PriceLevel.EXPENSIVE -> stringResource(Res.string.price_level_expensive)
    }

@Composable
fun levelColors(level: PriceLevel): Pair<Color, Color> {
    val p = LocalPriceColors.current
    return when (level) {
        PriceLevel.CHEAP -> p.cheapContainer to p.onCheapContainer
        PriceLevel.EXPENSIVE -> p.expensiveContainer to p.onExpensiveContainer
        PriceLevel.NORMAL ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
}

/**
 * Price inside a pill colored by [level]. The arrow repeats the color information (cheap downwards, expensive
 * upwards) for those who cannot tell green from red.
 */
@Composable
fun PricePill(
    price: Double,
    fuel: FuelType,
    level: PriceLevel,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    // Inline: "1,659 €/L" in a single row (list card); otherwise the unit below the price.
    online: Boolean = false
) {
    val (background, text) = levelColors(level)
    val unit = fuel.priceUnit.symbol
    Surface(color = background, contentColor = text, shape = MaterialTheme.shapes.small, modifier = modifier) {
        if (online) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.group, vertical = Spacing.tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LevelArrow(level)
                Text(formatDecimal(price, 3), style = style.asPrice())
                Text(
                    unit,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = Spacing.line, top = Spacing.line)
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.group, vertical = Spacing.item),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelArrow(level)
                    Text(formatDecimal(price, 3), style = style.asPrice())
                }
                Text(unit, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** The word under a price tag: where the price stands in its zone. An average price says nothing. */
val PriceWord.label: String?
    @Composable
    get() = when (this) {
        PriceWord.CHEAPEST -> stringResource(Res.string.price_word_cheapest)
        PriceWord.CHEAP -> stringResource(Res.string.price_word_cheap)
        PriceWord.AVERAGE -> null
        PriceWord.EXPENSIVE -> stringResource(Res.string.price_word_expensive)
    }

/** What a screen reader says about the position of the price in its zone. */
val PriceWord.spoken: String?
    @Composable
    get() = when (this) {
        PriceWord.CHEAPEST -> stringResource(Res.string.price_word_spoken_cheapest)
        PriceWord.CHEAP -> stringResource(Res.string.price_level_cheap)
        PriceWord.AVERAGE -> null
        PriceWord.EXPENSIVE -> stringResource(Res.string.price_level_expensive)
    }

/**
 * The price as a panel painted with the gradient of the fuel family: tabular figures, the thousandth smaller and
 * raised, the unit on the same line, and under them the word that says where it stands (so the level never rests on
 * color alone). A screen reader gets the whole price ("1,599") and [word], not the pieces; on screen the word is
 * [shownWord], which a list leaves out where its order already says it.
 *
 * With [animate] the digits that change roll vertically; with "reduce motion" they cut straight to the new value.
 */
@Composable
fun PriceTag(
    price: Double,
    fuel: FuelType,
    word: PriceWord?,
    modifier: Modifier = Modifier,
    shownWord: PriceWord? = word,
    style: TextStyle = LocalPriceTypography.current.panelMedium,
    animate: Boolean = false
) {
    val colors = LocalFuelFamilyColors.current[fuel.family]
    val shape = MaterialTheme.shapes.small
    val description = listOfNotNull(spokenPrice(price, fuel), word?.spoken).joinToString(", ")
    Column(
        modifier = modifier
            .background(familyBrush(fuel.family), shape)
            .border(PANEL_OUTLINE_WIDTH, colors.panelOutline, shape)
            .padding(horizontal = Spacing.group, vertical = Spacing.item)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // The unit beside the figures, on their baseline: the panel is one line lower than with it underneath.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.tight)) {
            PriceFigures(
                priceParts(price),
                style,
                colors.onPanel,
                roll = animate && !rememberReduceMotion(),
                modifier = Modifier.alignByBaseline()
            )
            Text(
                fuel.priceUnit.symbol,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPanel,
                modifier = Modifier.alignByBaseline()
            )
        }
        shownWord?.label?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = colors.onPanel) }
    }
}

private val PANEL_OUTLINE_WIDTH = 1.dp

@Composable
private fun PriceFigures(
    parts: PriceParts,
    style: TextStyle,
    color: Color,
    roll: Boolean,
    modifier: Modifier = Modifier
) {
    val typography = LocalPriceTypography.current
    val thousandth = SpanStyle(fontSize = typography.thousandthScale, baselineShift = typography.thousandthShift)
    if (!roll) {
        val text = buildAnnotatedString {
            append(parts.main)
            withStyle(thousandth) { append(parts.thousandth) }
        }
        Text(text, style = style, color = color, modifier = modifier)
    } else {
        Row(modifier) {
            parts.main.forEachIndexed { index, digit ->
                key(index) { RollingDigit(digit) { Text(it.toString(), style = style, color = color) } }
            }
            RollingDigit(parts.thousandth) {
                Text(buildAnnotatedString { withStyle(thousandth) { append(it) } }, style = style, color = color)
            }
        }
    }
}

/** One character that rolls up when it changes; the ones that do not change do not move. */
@Composable
private fun RollingDigit(digit: Char, content: @Composable (Char) -> Unit) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = digit,
        transitionSpec = {
            (slideInVertically(motion.fastSpatialSpec()) { it / 2 } + fadeIn(motion.fastEffectsSpec())) togetherWith
                (slideOutVertically(motion.fastSpatialSpec()) { -it / 2 } + fadeOut(motion.fastEffectsSpec()))
        },
        label = "price-digit"
    ) { content(it) }
}

@Composable
private fun LevelArrow(level: PriceLevel) {
    when (level) {
        PriceLevel.CHEAP -> Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp))
        PriceLevel.EXPENSIVE -> Icon(Icons.Filled.KeyboardArrowUp, null, Modifier.size(18.dp))
        PriceLevel.NORMAL -> Unit
    }
}
