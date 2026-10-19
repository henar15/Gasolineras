package com.example.gasolineras.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout

/** Motor HTTP especifico de cada plataforma (OkHttp en Android, Darwin en iOS). */
expect fun platformEngine(): HttpClientEngine

fun createHttpClient(engine: HttpClientEngine = platformEngine()): HttpClient =
    HttpClient(engine) {
        // Un 5xx no debe acabar parseado (ni guardado en cache) como si fuera el listado.
        expectSuccess = true
        // La respuesta del Ministerio pesa ~12 MB sin comprimir: damos margen.
        install(HttpTimeout) {
            requestTimeoutMillis = 90_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 90_000
        }
    }
