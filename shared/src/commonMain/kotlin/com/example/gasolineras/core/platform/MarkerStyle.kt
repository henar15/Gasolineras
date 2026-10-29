package com.example.gasolineras.core.platform

import com.example.gasolineras.core.domain.PriceLevel

/** How a station dot is drawn on the map far out: the dot's radius and the ring around it, in dp. */
data class MarkerStyle(val radiusDp: Float, val haloDp: Float)

/**
 * The dot of each price level (A-27). Far out the dots carry no price, so the level must not depend on color alone: a
 * cheap one is the biggest, an expensive one the smallest and with a thick ring. It is the same for any map engine.
 */
fun markerStyleFor(level: PriceLevel): MarkerStyle = when (level) {
    PriceLevel.CHEAP -> MarkerStyle(radiusDp = 8f, haloDp = 2.5f)
    PriceLevel.NORMAL -> MarkerStyle(radiusDp = 6.5f, haloDp = 2.5f)
    PriceLevel.EXPENSIVE -> MarkerStyle(radiusDp = 5f, haloDp = 4f)
}
