package com.example.gasolineras.core.utils

/**
 * Blocks the calling thread until [block] finishes. Only for the single startup read of the settings, so the first
 * frame already has the right theme; never use it anywhere else. Platforms that cannot block (web) return [default]
 * immediately and the caller picks the real value up later.
 */
expect fun <T> runBlockingAtStartup(default: T, block: suspend () -> T): T
