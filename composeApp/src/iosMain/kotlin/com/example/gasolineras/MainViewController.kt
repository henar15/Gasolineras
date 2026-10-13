package com.example.gasolineras

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private fun directorio(tipo: ULong): String =
    NSSearchPathForDirectoriesInDomains(tipo, NSUserDomainMask, true).first() as String

fun MainViewController() = ComposeUIViewController {
    App(cacheDir = directorio(NSCachesDirectory), ajustesDir = directorio(NSDocumentDirectory))
}
