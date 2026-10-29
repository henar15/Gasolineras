package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.browser.window
import org.w3c.dom.events.Event

private const val REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)"

/** The browser's `prefers-reduced-motion` media query; Compose Multiplatform does not read it on the web. */
@Composable
actual fun rememberReduceMotion(): Boolean {
    val query = remember { window.matchMedia(REDUCED_MOTION_QUERY) }
    var reduce by remember { mutableStateOf(query.matches) }
    DisposableEffect(query) {
        val onChange: (Event) -> Unit = { reduce = query.matches }
        query.addEventListener("change", onChange)
        onDispose { query.removeEventListener("change", onChange) }
    }
    return reduce
}
