package com.example.gasolineras.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.domain.util.marcaDe
import com.example.gasolineras.domain.util.monogramaMarca
import com.example.gasolineras.ui.theme.imageVector
import com.example.gasolineras.ui.theme.logoDe

private const val FONDO_BLANCO = 0xFFFFFFFF

/** Logo de la marca del [rotulo] o, si no hay aproximación, su monograma sobre primaryContainer. */
@Composable
fun LogoMarca(rotulo: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val logo = remember(rotulo) { logoDe(marcaDe(rotulo)) }
    val vector = remember(logo) { logo?.imageVector() }
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = logo?.let { Color(it.fondo) } ?: MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        // Fondos blancos: sin borde se pierden sobre la superficie clara.
        border = if (logo?.fondo == FONDO_BLANCO) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (vector != null) {
                // tint = Unspecified: los trazos llevan su propio color. fillMaxSize para que el
                // vector ocupe todo el hueco y no se quede en sus 24 dp intrínsecos.
                Icon(
                    vector,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.padding(size * 0.12f).fillMaxSize()
                )
            } else {
                Text(monogramaMarca(rotulo), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
