package com.example.gasolineras

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.example.gasolineras.core.di.initKoin
import com.example.gasolineras.core.navigation.BrowserBackBridge
import kotlinx.browser.document

/**
 * Web entry point: the same graph and the same [App] as Android and iOS. The page (`index.html`) loads the generated
 * `shared.js`, which calls this function; the viewport fills the document body.
 */
// ComposeViewport is still experimental in Compose Multiplatform 1.12.
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    initKoin()
    ComposeViewport {
        // The browser's back and forward buttons go through the same dispatcher as Escape and Navigation 3 (D10).
        BrowserBackBridge()
        // The first frame is painted: the "Cargando gasolineras…" splash in index.html is no longer needed.
        LaunchedEffect(Unit) { document.getElementById("splash")?.remove() }
        App()
    }
}
