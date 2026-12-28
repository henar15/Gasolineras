package com.example.gasolineras.core.theme

import androidx.compose.ui.unit.dp

/**
 * The spacing scale of the app (a 4 dp grid). The same thing has the same size on every screen: one horizontal
 * margin, one gap between the items of a list, one inner padding for cards, one gap between sections.
 */
object Spacing {
    /** Between the lines of a text group (title and subtitle). */
    val line = 2.dp

    /** Between tightly related elements: a label and its control, the badges of a row. */
    val tight = 4.dp

    /** Between sibling items (list rows, cards, chips) and between an icon and its text. */
    val item = 8.dp

    /** Between related groups inside a card or a form, and the vertical padding of a row. */
    val group = 12.dp

    /** Horizontal margin of every screen and sheet. */
    val screen = 16.dp

    /** Between the blocks (cards, groups of rows) that stack on a screen. */
    val block = 16.dp

    /** Inner padding of cards and rows, and the gap between the fields of a form. */
    val card = 16.dp

    /** Between sections of a screen or a sheet. */
    val section = 24.dp

    /** Padding around a centered message or empty state. */
    val message = 32.dp

    /** Minimum size of anything that can be touched. */
    val touchTarget = 48.dp
}
