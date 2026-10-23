package com.example.gasolineras.testing

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.gasolineras.core.database.AppDatabase
import com.example.gasolineras.core.database.getRoomDatabase
import kotlinx.coroutines.CoroutineDispatcher

/** A fresh in-memory database per test; [dispatcher] is the test's own, so that its scheduler also runs Room. */
fun createInMemoryDatabase(dispatcher: CoroutineDispatcher): AppDatabase =
    getRoomDatabase(
        Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(dispatcher)
    )
