package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.domain.brandMonogram
import com.example.gasolineras.core.domain.brandOf
import com.example.gasolineras.core.theme.imageVector
import com.example.gasolineras.core.theme.logoOf
import org.jetbrains.compose.resources.painterResource

private const val WHITE_BACKGROUND = 0xFFFFFFFF

/**
 * Logo de la marca del [rotulo]: el oficial (PNG de recursos) si lo hay, si no la aproximación
 * vectorial de respaldo y, sin ninguna de las dos, su monograma sobre primaryContainer.
 */
@Composable
fun BrandLogo(brandLabel: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val logo = remember(brandLabel) { logoOf(brandOf(brandLabel)) }
    val vector = remember(logo) { if (logo?.resource == null) logo?.imageVector() else null }
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = logo?.let { Color(it.background) } ?: MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        // Fondos blancos: sin borde se pierden sobre la superficie clara.
        border = if (logo?.background == WHITE_BACKGROUND) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            val resource = logo?.resource
            when {
                // El PNG ya trae su margen interior del 8 %: ocupa todo el badge.
                resource != null -> Image(
                    painterResource(resource),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                // tint = Unspecified: los trazos llevan su propio color. fillMaxSize para que el
                // vector ocupe todo el hueco y no se quede en sus 24 dp intrínsecos.
                vector != null -> Icon(
                    vector,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.padding(size * 0.12f).fillMaxSize()
                )
                else -> Text(brandMonogram(brandLabel), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}
