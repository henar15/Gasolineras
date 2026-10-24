package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** The browser's share sheet (Web Share) when it has one; otherwise the text is copied and [onCopy] runs. */
@Composable
actual fun rememberShare(onCopy: () -> Unit): (text: String) -> Unit {
    val copied by rememberUpdatedState(onCopy)
    return remember { { text -> shareOrCopy(text, onCopy = { copied() }) } }
}

// A dismissed sheet or a refused copy rejects the promise: it is caught so it does not show up as an unhandled error.
// The parameters are read by the JavaScript body, which detekt cannot see.
@Suppress("UnusedParameter")
@OptIn(ExperimentalWasmJsInterop::class)
private fun shareOrCopy(text: String, onCopy: () -> Unit): Unit = js(
    """{
    if (navigator.share) {
        navigator.share({ text: text }).catch(function () {});
    } else if (navigator.clipboard) {
        navigator.clipboard.writeText(text).then(function () { onCopy(); }, function () {});
    }
}"""
)
