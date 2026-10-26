package com.example.gasolineras.core.data

import kotlin.io.encoding.Base64

/** One cache entry as text: the save time (ms) on the first line and the bytes in Base64 on the second. */
internal object PriceCacheText {
    fun encode(savedAtMs: Long, bytes: ByteArray): String = "$savedAtMs\n${Base64.encode(bytes)}"

    /** null if the text is not a complete entry (the cache is disposable: a damaged entry is just a miss). */
    fun decode(text: String): CacheEntry? {
        val time = text.substringBefore('\n', missingDelimiterValue = "").toLongOrNull()
        val bytes = try {
            Base64.decode(text.substringAfter('\n'))
        } catch (_: IllegalArgumentException) {
            null
        }
        return if (time != null && bytes != null) CacheEntry(bytes, time) else null
    }
}
