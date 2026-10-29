package com.example.gasolineras.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PriceTypographyTest {
    private val typography = priceTypography(Typography())

    @Test
    fun `given the price styles when reading them then all use tabular figures in black weight`() {
        listOf(typography.panelLarge, typography.panelMedium, typography.panelSmall).forEach { style ->
            assertEquals("tnum", style.fontFeatureSettings)
            assertEquals(FontWeight.Black, style.fontWeight)
        }
    }

    @Test
    fun `given the three sizes when comparing them then large is bigger than medium and medium than small`() {
        assertTrue(typography.panelLarge.fontSize.value > typography.panelMedium.fontSize.value)
        assertTrue(typography.panelMedium.fontSize.value > typography.panelSmall.fontSize.value)
    }

    @Test
    fun `given the thousandth when reading its tokens then it is smaller than the digits and raised`() {
        assertTrue(typography.thousandthScale.isEm, "la milésima va en em")
        assertTrue(typography.thousandthScale.value < 1f)
        assertEquals(BaselineShift.Superscript, typography.thousandthShift)
    }

    @Test
    fun `given any text style when marking it as a price then its size is kept`() {
        val base = Typography().titleMedium
        val price = base.asPrice()

        assertEquals(base.fontSize, price.fontSize)
        assertEquals("tnum", price.fontFeatureSettings)
        assertEquals(FontWeight.Black, price.fontWeight)
    }
}
