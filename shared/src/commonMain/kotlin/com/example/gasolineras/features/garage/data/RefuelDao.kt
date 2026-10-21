package com.example.gasolineras.features.garage.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RefuelDao {
    /** Most recent first. */
    @Query("SELECT * FROM refuels ORDER BY dateMs DESC")
    fun observeAll(): Flow<List<RefuelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(refuel: RefuelEntity)

    @Query("DELETE FROM refuels WHERE id = :id")
    suspend fun delete(id: String)
}
