package com.example.gasolineras.core.utils

/** A price written to three decimals, split so the thousandth can be drawn smaller and raised. */
data class PriceParts(val main: String, val thousandth: Char) {
    /** The price as one number, which is what a screen reader must say. */
    val whole: String get() = main + thousandth
}

fun priceParts(price: Double): PriceParts {
    val text = formatDecimal(price, 3)
    return PriceParts(main = text.dropLast(1), thousandth = text.last())
}
