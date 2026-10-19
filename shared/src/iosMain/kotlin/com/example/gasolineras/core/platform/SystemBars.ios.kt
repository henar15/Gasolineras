package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable

/** On iOS the status bar is handled by the host UIViewController (iosApp). */
@Composable
actual fun ApplySystemBars(dark: Boolean) = Unit
