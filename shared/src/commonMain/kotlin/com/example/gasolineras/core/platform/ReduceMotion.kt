package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable

/**
 * Whether the user asked the system for less motion. Animations then jump to their end state instead of moving. It
 * follows the setting while the screen is shown. Compose Multiplatform does not read it on its own on every target.
 */
@Composable
expect fun rememberReduceMotion(): Boolean
