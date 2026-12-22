package com.example.gasolineras.core.database

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.example.gasolineras.features.favorites.data.FavoriteDao
import com.example.gasolineras.features.favorites.data.FavoriteEntity
import com.example.gasolineras.features.garage.data.ProfileDao
import com.example.gasolineras.features.garage.data.ProfileEntity
import com.example.gasolineras.features.garage.data.RefuelDao
import com.example.gasolineras.features.garage.data.RefuelEntity
import com.example.gasolineras.features.stationdetail.data.HistoryCacheEntity
import com.example.gasolineras.features.stationdetail.data.HistoryDao

/**
 * Bump this on every schema change while developing (the dev-only destructive fallback drops the tables when the
 * version changes). **Before a release**: remove the fallback in [getRoomDatabase], add the migrations and commit the
 * exported schema.
 */
const val APP_DATABASE_VERSION: Int = 5

/** The user's data (refuels, favorites, car profiles) and cached daily price history. The composition root. */
@Database(
    entities = [RefuelEntity::class, FavoriteEntity::class, ProfileEntity::class, HistoryCacheEntity::class],
    version = APP_DATABASE_VERSION
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun refuelDao(): RefuelDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun profileDao(): ProfileDao
    abstract fun historyDao(): HistoryDao
}

expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

/**
 * Builds the database from a platform [builder]. The platform source set picks the SQLite driver and the query
 * context (they are not available in common code), so this only adds the shared rules.
 */
fun getRoomDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase = builder
    // Development only: nobody has data yet. Remove it (and add migrations) before a release.
    .fallbackToDestructiveMigration(dropAllTables = true)
    .build()
