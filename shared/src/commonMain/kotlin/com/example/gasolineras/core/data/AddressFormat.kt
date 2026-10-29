package com.example.gasolineras.core.data

private val FIRST_TWO_WORDS = Regex("""^(\S+)\s+(\S+)""")

/**
 * The Ministry sometimes writes the street type twice ("CALLE CALLE DE LADERA…"). The repeated first word is dropped
 * (whatever its case); a repeated number is kept, and anything else is only trimmed.
 */
internal fun normalizeAddress(raw: String): String {
    val address = raw.trim()
    val (first, second) = FIRST_TWO_WORDS.find(address)?.destructured ?: return address
    val repeated = first.equals(second, ignoreCase = true) && first.any(Char::isLetter)
    return if (repeated) address.substringAfter(first).trimStart() else address
}
