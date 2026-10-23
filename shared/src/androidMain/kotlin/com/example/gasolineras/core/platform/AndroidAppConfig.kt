package com.example.gasolineras.core.platform

/** What the price-drop notification needs from the app module: a monochrome small icon. */
data class NotificationConfig(val smallIconRes: Int)

/** Intent actions shared by the app module (entry point, shortcuts) and platform code (notifications). */
object AppIntentActions {
    const val CHEAPEST = "com.example.gasolineras.CHEAPEST"
    const val FAVORITES = "com.example.gasolineras.FAVORITES"
}

/**
 * Transitional holder: the app module sets it once in `Application.onCreate`. Phase 6 replaces it with
 * Koin bindings in the platform module.
 */
object AndroidAppConfig {
    lateinit var ads: AdsConfig
    lateinit var notifications: NotificationConfig
}
