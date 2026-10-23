package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** The browser's share sheet (Web Share API) when it has one; otherwise nothing happens. */
@Composable
actual fun rememberShare(): (text: String) -> Unit = remember { { text -> shareText(text) } }

// A dismissed sheet rejects the promise: it is caught so it does not show up as an unhandled error. [text] is read by
// the JavaScript body, which detekt cannot see.
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun shareText(text: String): Unit =
    js("{ if (navigator.share) { navigator.share({ text: text }).catch(function () {}); } }")
