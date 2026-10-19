package com.example.gasolineras.domain.util

/** Minúsculas sin tildes, diéresis ni eñes: "ÁVILA" y "avila", "Logroño" y "logrono" casan. */
fun withoutAccents(s: String): String {
    val sb = StringBuilder(s.length)
    for (c in s.lowercase()) {
        sb.append(
            when (c) {
                'á', 'à', 'ä', 'â' -> 'a'
                'é', 'è', 'ë', 'ê' -> 'e'
                'í', 'ì', 'ï', 'î' -> 'i'
                'ó', 'ò', 'ö', 'ô' -> 'o'
                'ú', 'ù', 'ü', 'û' -> 'u'
                'ñ' -> 'n'
                'ç' -> 'c'
                else -> c
            }
        )
    }
    return sb.toString()
}
