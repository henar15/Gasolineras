package com.example.gasolineras.core.platform

/**
 * Moves [origin] to [destination], replacing the destination if it already exists. It is what the repositories use to
 * write atomically (temporary file and then move).
 *
 * `SystemFileSystem.atomicMove` is not used on Android: kotlinx-io pulls its JVM artifact, which needs
 * `java.nio.file.Files` (API 26+), and on Android 7.0/7.1 (API 24-25) it throws UnsupportedOperationException.
 *
 * @throws kotlinx.io.IOException if it could not be moved.
 */
expect fun moveReplacing(origin: String, destination: String)
