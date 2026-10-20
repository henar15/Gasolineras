package com.example.gasolineras.core.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.gasolineras.features.favorites.data.FavoriteDao
import com.example.gasolineras.features.favorites.data.FavoriteEntity
import com.example.gasolineras.features.garage.data.ProfileDao
import com.example.gasolineras.features.garage.data.ProfileEntity
import com.example.gasolineras.features.garage.data.RefuelDao
import com.example.gasolineras.features.garage.data.RefuelEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlin.coroutines.CoroutineContext

/**
 * Bump this on every schema change while developing (the dev-only destructive fallback drops the tables when the
 * version changes). **Before a release**: remove the fallback in [getRoomDatabase], add the migrations and commit the
 * exported schema.
 */
const val APP_DATABASE_VERSION: Int = 3

/** The user's data (refuels, favorites, car profiles). The composition root: it knows every feature's entities. */
@Database(entities = [RefuelEntity::class, FavoriteEntity::class, ProfileEntity::class], version = APP_DATABASE_VERSION)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun refuelDao(): RefuelDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun profileDao(): ProfileDao
}

expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

fun getRoomDatabase(
    builder: RoomDatabase.Builder<AppDatabase>,
    queryContext: CoroutineContext = Dispatchers.IO
): AppDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(queryContext)
    // Development only: nobody has data yet. Remove it (and add migrations) before a release.
    .fallbackToDestructiveMigration(dropAllTables = true)
    .build()
