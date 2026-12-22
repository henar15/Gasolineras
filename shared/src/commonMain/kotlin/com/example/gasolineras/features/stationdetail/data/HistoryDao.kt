package com.example.gasolineras.features.stationdetail.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

@Dao
interface HistoryDao {
    @Query(
        "SELECT * FROM history_cache " +
            "WHERE municipalityId = :municipalityId AND productId = :productId AND dateIso IN (:datesIso)"
    )
    suspend fun findSlices(
        municipalityId: String,
        productId: String,
        datesIso: List<String>
    ): List<HistoryCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HistoryCacheEntity)

    @Query("DELETE FROM history_cache WHERE dateIso < :cutoffIso")
    suspend fun deleteOlderThan(cutoffIso: String)
}
