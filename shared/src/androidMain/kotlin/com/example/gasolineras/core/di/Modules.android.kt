package com.example.gasolineras.core.di

import com.example.gasolineras.core.platform.AppDirectories
import com.example.gasolineras.core.settings.preferencesStorage
import okio.FileSystem
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

actual val platformModule = module {
    single {
        val context = androidContext()
        AppDirectories(cache = context.cacheDir.absolutePath, settings = context.filesDir.absolutePath)
    }
    single { preferencesStorage(FileSystem.SYSTEM, get<AppDirectories>().settings) }
}
