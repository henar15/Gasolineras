package com.example.gasolineras.core.utils

import kotlinx.coroutines.runBlocking

actual fun <T> runBlockingAtStartup(default: T, block: suspend () -> T): T = runBlocking { block() }
