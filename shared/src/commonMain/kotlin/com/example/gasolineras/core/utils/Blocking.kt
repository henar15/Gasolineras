package com.example.gasolineras.core.utils

/**
 * Blocks the calling thread until [block] finishes. Only for the single startup read of the settings, so the first
 * frame already has the right theme; never use it anywhere else.
 */
expect fun <T> runBlockingAtStartup(block: suspend () -> T): T
