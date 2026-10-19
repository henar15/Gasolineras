package com.example.gasolineras.testing.network

import com.example.gasolineras.core.network.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode

internal typealias MockHandler = suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

/** The app HTTP client (same plugins and `expectSuccess`) over a [MockEngine] driven by [handler]. */
internal fun testHttpClient(handler: MockHandler): HttpClient = createHttpClient(MockEngine(handler))

internal fun MockRequestHandleScope.status(code: HttpStatusCode, body: String = ""): HttpResponseData =
    respond(content = body, status = code)
