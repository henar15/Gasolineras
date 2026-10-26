package com.example.gasolineras.core.data

import kotlinx.coroutines.await
import kotlin.js.Promise
import kotlin.time.Clock

/**
 * Web: each listing is a text file ([PriceCacheText]) in the Origin Private File System (needs a secure context, like
 * the database). It uses the asynchronous API on the main thread. If OPFS is missing or refuses, every read is a miss
 * and every save is dropped, exactly like [NoPriceCache]: the cache is disposable and never shows an error.
 */
@OptIn(ExperimentalWasmJsInterop::class)
class OpfsPriceCache(private val clock: Clock) : PriceCache {
    private fun file(key: String) = "$key-v3.txt"

    override suspend fun read(key: String): CacheEntry? =
        opfsRead(file(key)).await<JsString?>()?.toString()?.let(PriceCacheText::decode)

    override suspend fun save(key: String, bytes: ByteArray) {
        opfsWrite(file(key), PriceCacheText.encode(clock.now().toEpochMilliseconds(), bytes)).await<JsAny?>()
    }

    override fun expired(entry: CacheEntry): Boolean =
        clock.now().toEpochMilliseconds() - entry.savedAtMs > StationCache.TTL_MS
}

// The parameters are read by the JavaScript bodies. A missing file or a refused OPFS answers null (a miss).
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun opfsRead(name: String): Promise<JsString?> = js(
    """(async () => {
    try {
        const dir = await navigator.storage.getDirectory();
        const file = await (await dir.getFileHandle(name)).getFile();
        return await file.text();
    } catch (e) { return null; }
})()"""
)

@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun opfsWrite(name: String, text: String): Promise<JsAny?> = js(
    """(async () => {
    try {
        const dir = await navigator.storage.getDirectory();
        const writable = await (await dir.getFileHandle(name, { create: true })).createWritable();
        await writable.write(text);
        await writable.close();
    } catch (e) { }
    return null;
})()"""
)
