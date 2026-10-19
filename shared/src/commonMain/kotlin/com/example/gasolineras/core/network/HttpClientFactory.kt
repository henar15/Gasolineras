package com.example.gasolineras.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout

/** Platform-specific HTTP engine (OkHttp on Android, Darwin on iOS). */
expect fun platformEngine(): HttpClientEngine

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
