package com.example.gasolineras.core.platform

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** On Apple, kotlinx-io 0.9.1 does rename(2): atomic and replaces the destination if it exists. */
actual fun moveReplacing(origin: String, destination: String) {
    SystemFileSystem.atomicMove(Path(origin), Path(destination))
}
