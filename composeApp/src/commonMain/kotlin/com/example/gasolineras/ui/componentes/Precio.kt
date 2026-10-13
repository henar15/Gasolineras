package com.example.gasolineras.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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

enum class NivelPrecio { BARATO, NORMAL, CARO }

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

/** Precio en grande dentro de una pildora coloreada por [nivel]: "1,659" + "EUR/L". */
@Composable
fun PildoraPrecio(
    precio: Double,
    nivel: NivelPrecio,
    modifier: Modifier = Modifier,
    estilo: TextStyle = MaterialTheme.typography.titleLarge
) {
    val (fondo, texto) = coloresNivel(nivel)
    Surface(color = fondo, contentColor = texto, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(formatearDecimal(precio, 3), style = estilo, fontWeight = FontWeight.Black)
            Text("\u20ac/L", style = MaterialTheme.typography.labelSmall)
        }
    }
}
