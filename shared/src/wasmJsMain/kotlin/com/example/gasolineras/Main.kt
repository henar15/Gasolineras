package com.example.gasolineras

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.example.gasolineras.core.di.initKoin

/**
 * Web entry point: the same graph and the same [App] as Android and iOS. The page (`index.html`) loads the generated
 * `shared.js`, which calls this function; the viewport fills the document body.
 */
// ComposeViewport is still experimental in Compose Multiplatform 1.12.
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    ComposeViewport {
        App()
    }
}
