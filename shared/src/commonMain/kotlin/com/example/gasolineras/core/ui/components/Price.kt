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
import com.example.gasolineras.core.utils.formatDecimal

enum class PriceLevel(val spoken: String?) {
    CHEAP("de las m\u00e1s baratas"),
    NORMAL(null),
    EXPENSIVE("de las m\u00e1s caras")
}

/** Barato = cuartil inferior de los resultados; caro = cuartil superior. */
fun priceLevel(price: Double, cheap: Double?, expensive: Double?): PriceLevel = when {
    cheap == null || expensive == null || cheap >= expensive -> PriceLevel.NORMAL
    price <= cheap -> PriceLevel.CHEAP
    price >= expensive -> PriceLevel.EXPENSIVE
    else -> PriceLevel.NORMAL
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
 * Precio dentro de una pildora coloreada por [nivel]. La flecha repite la informacion del color
 * (barata hacia abajo, cara hacia arriba) para quien no distingue verde/rojo.
 */
@Composable
fun PricePill(
    price: Double,
    level: PriceLevel,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    // En linea: "1,659 \u20ac/L" en una sola fila (tarjeta de lista); si no, \u20ac/L debajo del precio.
    online: Boolean = false
) {
    val (background, text) = levelColors(level)
    Surface(color = background, contentColor = text, shape = MaterialTheme.shapes.small, modifier = modifier) {
        if (online) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LevelArrow(level)
                Text(formatDecimal(price, 3), style = style, fontWeight = FontWeight.Black)
                Text(
                    "\u20ac/L",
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
                Text("\u20ac/L", style = MaterialTheme.typography.labelSmall)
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
