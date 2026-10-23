package com.example.gasolineras.core.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.LocalPriceColors
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.PriceLevel
import com.example.gasolineras.core.domain.priceUnit
import com.example.gasolineras.core.utils.formatDecimal
import com.example.gasolineras.core.utils.symbol
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.price_level_cheap
import com.example.gasolineras.resources.price_level_expensive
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
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LevelArrow(level)
                Text(formatDecimal(price, 3), style = style, fontWeight = FontWeight.Black)
                Text(
                    unit,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelArrow(level)
                    Text(formatDecimal(price, 3), style = style, fontWeight = FontWeight.Black)
                }
                Text(unit, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun LevelArrow(level: PriceLevel) {
    when (level) {
        PriceLevel.CHEAP -> Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp))
        PriceLevel.EXPENSIVE -> Icon(Icons.Filled.KeyboardArrowUp, null, Modifier.size(18.dp))
        PriceLevel.NORMAL -> Unit
    }
}
