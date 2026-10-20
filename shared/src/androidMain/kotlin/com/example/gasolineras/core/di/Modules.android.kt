package com.example.gasolineras.core.di

import androidx.room3.Room
import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.settings.preferencesStorage
import okio.FileSystem
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

private const val DATABASE_FILE = "gasolineras.db"

actual val platformModule = module {
    single {
        val context = androidContext()
        AppDirectories(cache = context.cacheDir.absolutePath, settings = context.filesDir.absolutePath)
    }
    single { preferencesStorage(FileSystem.SYSTEM, get<AppDirectories>().settings) }
    single {
        Room.databaseBuilder<AppDatabase>(
            context = androidContext(),
            name = "${get<AppDirectories>().settings}/$DATABASE_FILE"
        )
    }
}
