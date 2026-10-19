package com.example.gasolineras

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private fun directoryPath(type: ULong): String =
    NSSearchPathForDirectoriesInDomains(type, NSUserDomainMask, true).first() as String

fun MainViewController() = ComposeUIViewController {
    App(cacheDir = directoryPath(NSCachesDirectory), settingsDir = directoryPath(NSDocumentDirectory))
}
