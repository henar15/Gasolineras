package com.example.gasolineras.testing

import com.example.gasolineras.core.data.CacheEntry
import com.example.gasolineras.core.data.PriceCache

/** In-memory [PriceCache]: entries live in a map and [staleEntries] decides whether they count as expired. */
internal class FakePriceCache(var staleEntries: Boolean = false) : PriceCache {

    private val entries = mutableMapOf<String, CacheEntry>()

    override fun read(key: String): CacheEntry? = entries[key]

    override fun save(key: String, bytes: ByteArray) {
        entries[key] = CacheEntry(bytes, savedAtMs = 0L)
    }

    override fun expired(entry: CacheEntry): Boolean = staleEntries
}
