package com.example.gasolineras.core.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/**
 * Type of the prices. The system font with tabular figures (`tnum`), so a column of prices aligns by digit and the
 * rolling figures do not jitter; a font of its own can be added later by role.
 *
 * The thousandth (the last digit of "1,599") is smaller than the rest and raised: [thousandthScale] is a fraction
 * of the size of the digits and [thousandthShift] lifts it.
 */
@Immutable
data class PriceTypography(
    val panelLarge: TextStyle,
    val panelMedium: TextStyle,
    val panelSmall: TextStyle,
    val thousandthScale: TextUnit,
    val thousandthShift: BaselineShift
)

// A design token like LocalPriceColors: the price type travels with the theme, not through every parameter list.
@Suppress("CompositionLocalAllowlist")
val LocalPriceTypography = staticCompositionLocalOf<PriceTypography> { error("Sin TemaGasolineras") }

/** Marks any style as a price: black weight and tabular figures, keeping its size. */
fun TextStyle.asPrice(): TextStyle = copy(fontWeight = FontWeight.Black, fontFeatureSettings = "tnum")

internal fun priceTypography(base: Typography): PriceTypography = PriceTypography(
    panelLarge = base.displaySmall.asPrice(),
    panelMedium = base.headlineSmall.asPrice(),
    panelSmall = base.titleMedium.asPrice(),
    thousandthScale = 0.6.em,
    thousandthShift = BaselineShift.Superscript
)
