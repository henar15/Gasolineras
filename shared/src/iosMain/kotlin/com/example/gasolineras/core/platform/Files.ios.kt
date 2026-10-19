package com.example.gasolineras.core.platform

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** En Apple, kotlinx-io 0.9.1 hace rename(2): atómico y sustituye al destino si existe. */
actual fun moveReplacing(origin: String, destination: String) {
    SystemFileSystem.atomicMove(Path(origin), Path(destination))
}
