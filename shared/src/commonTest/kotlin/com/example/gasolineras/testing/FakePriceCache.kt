package com.example.gasolineras.testing

import com.example.gasolineras.core.data.CacheEntry
import com.example.gasolineras.core.data.PriceCache

/** In-memory [PriceCache]: entries live in a map and [staleEntries] decides whether they count as expired. */
internal class FakePriceCache(var staleEntries: Boolean = false) : PriceCache {

    private val entries = mutableMapOf<String, CacheEntry>()

    override suspend fun read(key: String): CacheEntry? = entries[key]

    override suspend fun save(key: String, bytes: ByteArray) = put(key, bytes)

    /** Non-suspending seeding for setup code outside a coroutine. */
    fun put(key: String, bytes: ByteArray) {
        entries[key] = CacheEntry(bytes, savedAtMs = 0L)
    }

    override fun expired(entry: CacheEntry): Boolean = staleEntries
}
