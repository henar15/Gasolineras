package com.example.gasolineras.core.di

import androidx.room3.Room
import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.AppDatabaseConstructor
import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.settings.preferencesStorage
import okio.FileSystem
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private const val DATABASE_FILE = "gasolineras.db"

actual val platformModule = module {
    single { AppDirectories(cache = directoryPath(NSCachesDirectory), settings = directoryPath(NSDocumentDirectory)) }
    single { preferencesStorage(FileSystem.SYSTEM, get<AppDirectories>().settings) }
    single {
        Room.databaseBuilder<AppDatabase>(
            name = "${get<AppDirectories>().settings}/$DATABASE_FILE",
            factory = { AppDatabaseConstructor.initialize() }
        )
    }
}

private fun directoryPath(type: ULong): String =
    NSSearchPathForDirectoriesInDomains(type, NSUserDomainMask, true).first() as String
