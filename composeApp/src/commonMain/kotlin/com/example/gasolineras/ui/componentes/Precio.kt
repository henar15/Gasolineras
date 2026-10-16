package com.example.gasolineras.ui.componentes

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
import com.example.gasolineras.ui.format.formatearDecimal
import com.example.gasolineras.ui.theme.LocalColoresPrecio

enum class NivelPrecio(val hablado: String?) {
    BARATO("de las m\u00e1s baratas"),
    NORMAL(null),
    CARO("de las m\u00e1s caras")
}

/** Barato = cuartil inferior de los resultados; caro = cuartil superior. */
fun nivelPrecio(precio: Double, barato: Double?, caro: Double?): NivelPrecio = when {
    barato == null || caro == null || barato >= caro -> NivelPrecio.NORMAL
    precio <= barato -> NivelPrecio.BARATO
    precio >= caro -> NivelPrecio.CARO
    else -> NivelPrecio.NORMAL
}

@Composable
fun coloresNivel(nivel: NivelPrecio): Pair<Color, Color> {
    val p = LocalColoresPrecio.current
    return when (nivel) {
        NivelPrecio.BARATO -> p.baratoContainer to p.onBaratoContainer
        NivelPrecio.CARO -> p.caroContainer to p.onCaroContainer
        NivelPrecio.NORMAL ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
}

/**
 * Precio dentro de una pildora coloreada por [nivel]. La flecha repite la informacion del color
 * (barata hacia abajo, cara hacia arriba) para quien no distingue verde/rojo.
 */
@Composable
fun PildoraPrecio(
    precio: Double,
    nivel: NivelPrecio,
    modifier: Modifier = Modifier,
    estilo: TextStyle = MaterialTheme.typography.titleMedium,
    // En linea: "1,659 \u20ac/L" en una sola fila (tarjeta de lista); si no, \u20ac/L debajo del precio.
    enLinea: Boolean = false
) {
    val (fondo, texto) = coloresNivel(nivel)
    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.small, modifier = modifier) {
        if (enLinea) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlechaNivel(nivel)
                Text(formatearDecimal(precio, 3), style = estilo, fontWeight = FontWeight.Black)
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
                    FlechaNivel(nivel)
                    Text(formatearDecimal(precio, 3), style = estilo, fontWeight = FontWeight.Black)
                }
                Text("\u20ac/L", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun FlechaNivel(nivel: NivelPrecio) {
    when (nivel) {
        NivelPrecio.BARATO -> Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp))
        NivelPrecio.CARO -> Icon(Icons.Filled.KeyboardArrowUp, null, Modifier.size(18.dp))
        NivelPrecio.NORMAL -> Unit
    }
}
