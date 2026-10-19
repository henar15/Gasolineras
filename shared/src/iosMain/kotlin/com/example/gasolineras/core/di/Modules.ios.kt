package com.example.gasolineras.core.di

import com.example.gasolineras.core.platform.AppDirectories
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

actual val platformModule = module {
    single { AppDirectories(cache = directoryPath(NSCachesDirectory), settings = directoryPath(NSDocumentDirectory)) }
}

private fun directoryPath(type: ULong): String =
    NSSearchPathForDirectoriesInDomains(type, NSUserDomainMask, true).first() as String
