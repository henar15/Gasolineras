package com.example.gasolineras.core.platform

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun HandleBack(active: Boolean, onBack: () -> Unit) = BackHandler(enabled = active, onBack = onBack)
