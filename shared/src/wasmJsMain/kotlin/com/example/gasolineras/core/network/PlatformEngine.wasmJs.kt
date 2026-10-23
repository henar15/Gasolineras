package com.example.gasolineras.core.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js

/** The browser's Fetch API. */
actual fun platformEngine(): HttpClientEngine = Js.create()
