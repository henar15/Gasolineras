package com.example.gasolineras.features.favorites.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    /** In the order they were added (rowid grows with every insert). */
    @Query("SELECT * FROM favorites ORDER BY rowid")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT COUNT(*) FROM favorites WHERE id = :id")
    suspend fun count(id: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    /** Does nothing if the favorite no longer exists (a background job may update one that was just removed). */
    @Update
    suspend fun update(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String)

    /** Removes the favorite if it exists, adds it otherwise: one transaction, one emission. */
    @Transaction
    suspend fun toggle(favorite: FavoriteEntity) {
        if (count(favorite.id) > 0) delete(favorite.id) else insert(favorite)
    }
}
