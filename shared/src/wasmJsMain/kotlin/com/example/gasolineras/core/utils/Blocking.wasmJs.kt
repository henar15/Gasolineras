package com.example.gasolineras.core.utils

/** The browser has a single thread and cannot block it: the caller starts with [default] and reads the stored value later. */
actual fun <T> runBlockingAtStartup(default: T, block: suspend () -> T): T = default
