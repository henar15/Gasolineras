package com.example.gasolineras.core.di.modules

import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.getRoomDatabase
import org.koin.dsl.module

/** The user's database (the platform provides the builder: Android needs a Context, iOS a path). */
val databaseModule = module {
    single { getRoomDatabase(get()) }
    single { get<AppDatabase>().refuelDao() }
    single { get<AppDatabase>().favoriteDao() }
    single { get<AppDatabase>().profileDao() }
    single { get<AppDatabase>().historyDao() }
}
