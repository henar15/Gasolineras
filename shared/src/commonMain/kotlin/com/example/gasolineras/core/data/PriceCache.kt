package com.example.gasolineras.core.data

/**
 * Where already processed listings are kept between runs, one per key ("todas", "prov-05"...). The repository only
 * knows this contract: files on Android and iOS ([StationCache]), nothing on web ([NoPriceCache]).
 */
interface PriceCache {
    /** null if there is no entry or it cannot be read. */
    fun read(key: String): CacheEntry?

    fun save(key: String, bytes: ByteArray)

    fun expired(entry: CacheEntry): Boolean
}

/** No cache at all: every read is a miss and every entry counts as expired, so the repository always asks the network. */
object NoPriceCache : PriceCache {
    override fun read(key: String): CacheEntry? = null

    override fun save(key: String, bytes: ByteArray) = Unit

    override fun expired(entry: CacheEntry): Boolean = true
}
