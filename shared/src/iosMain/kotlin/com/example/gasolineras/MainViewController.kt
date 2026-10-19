package com.example.gasolineras

import androidx.compose.ui.window.ComposeUIViewController
import com.example.gasolineras.core.di.initKoin

fun MainViewController() = ComposeUIViewController(configure = { initKoin() }) {
    App()
}
