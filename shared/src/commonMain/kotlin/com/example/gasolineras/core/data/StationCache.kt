package com.example.gasolineras.core.data

import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.time.Clock

class CacheEntry(val data: ByteArray, val savedAtMs: Long)

/**
 * Stores already processed listings on disk (compact binary, see CacheCodec), one per [key] ("todas", "prov-05"...),
 * to paint the list instantly while it refreshes from the network.
 */
class StationCache(private val directoryPath: String, private val clock: Clock) : PriceCache {

    private fun nowMs(): Long = clock.now().toEpochMilliseconds()

    // Version in the name: if the format changes, the old cache is simply ignored.
    private fun data(key: String) = Path(directoryPath, "$key-v3.pb")
    private fun brand(key: String) = Path(directoryPath, "$key-v3.ts")

    /** null if there is no entry or it cannot be read (the cache is disposable: a damaged file is just a miss). */
    override suspend fun read(key: String): CacheEntry? {
        val data = data(key)
        val brand = brand(key)
        if (!SystemFileSystem.exists(data) || !SystemFileSystem.exists(brand)) return null
        return try {
            val bytes = SystemFileSystem.source(data).buffered().use { it.readByteArray() }
            val ts = SystemFileSystem.source(brand).buffered().use { it.readString() }.trim().toLong()
            CacheEntry(bytes, ts)
        } catch (_: IOException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    override suspend fun save(key: String, bytes: ByteArray) {
        val brand = brand(key)
        // The mark is written afterwards: if it is cut halfway, the entry stays incomplete and is ignored.
        SystemFileSystem.delete(brand, mustExist = false)
        SystemFileSystem.sink(data(key)).buffered().use { it.write(bytes) }
        SystemFileSystem.sink(brand).buffered().use { it.writeString(nowMs().toString()) }
    }

    override fun expired(entry: CacheEntry): Boolean = nowMs() - entry.savedAtMs > TTL_MS

    companion object {
        /** The Ministry updates prices every ~30 min. */
        const val TTL_MS = 30 * 60 * 1000L
    }
}
