package com.example.gasolineras.core.platform

/** Where the app stores its files. Provided by each platform. */
class AppDirectories(
    /** Disposable data (downloaded prices): it may be cleared by the user. */
    val cache: String,
    /** User data that must survive "clear cache" (theme, car, favorites...). */
    val settings: String
)
