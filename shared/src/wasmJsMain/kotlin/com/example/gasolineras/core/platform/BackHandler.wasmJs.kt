package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable

// The browser's back button is not wired to the app yet (no browser history in the web spike): it does nothing.
@Composable
actual fun HandleBack(active: Boolean, onBack: () -> Unit) = Unit
