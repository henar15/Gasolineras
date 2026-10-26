package com.example.gasolineras.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.plugin
import kotlinx.io.IOException

/** Platform-specific HTTP engine (OkHttp on Android, Darwin on iOS). */
expect fun platformEngine(): HttpClientEngine

@Suppress("TooGenericExceptionCaught")
fun createHttpClient(engine: HttpClientEngine = platformEngine()): HttpClient =
    HttpClient(engine) {
        // A 5xx must not end up parsed (or stored in the cache) as if it were the listing.
        expectSuccess = true
        // The Ministry response weighs ~12 MB uncompressed: we leave some margin.
        install(HttpTimeout) {
            requestTimeoutMillis = 90_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 90_000
        }
    }
        .also { client ->
            client.plugin(HttpSend).intercept { request ->
                try {
                    execute(request)
                } catch (e: Error) {
                    // The Js engine reports a rejected browser fetch (CORS, offline) as a plain kotlin.Error, which no
                    // `catch (e: Exception)` sees: it would end the coroutine uncaught. Only that exact class is
                    // translated; any other Error (out of memory...) keeps propagating.
                    if (e::class == Error::class) throw IOException(e.message, e) else throw e
                }
            }
        }
