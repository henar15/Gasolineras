package com.example.gasolineras.features.garage.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.gasolineras.core.domain.VehicleProfile
import kotlinx.coroutines.flow.Flow

/**
 * Every operation that changes more than one row (or checks a rule before changing one) is a single transaction, so
 * observers only ever see states that respect the rules: at least one car, exactly one of them active.
 */
// A DAO is the whole SQL surface of one table: its queries and the transactions built from them stay together.
@Suppress("TooManyFunctions")
@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY position")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun find(id: String): ProfileEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM profiles")
    suspend fun lastPosition(): Int

    @Query("SELECT id FROM profiles ORDER BY position LIMIT 1")
    suspend fun firstId(): String?

    @Insert
    suspend fun insert(profile: ProfileEntity)

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun delete(id: String)

    /** Marks [id] as the only active car. */
    @Query("UPDATE profiles SET active = (id = :id)")
    suspend fun setActive(id: String)

    /** Creates [initial] (which must be active) when there are no cars at all. */
    @Transaction
    suspend fun seedIfEmpty(initial: ProfileEntity) {
        if (count() == 0) insert(initial)
    }

    /** Activates [id] if it exists. */
    @Transaction
    suspend fun activate(id: String) {
        if (find(id) != null) setActive(id)
    }

    /** Appends [profile] at the end of the list and makes it the active one. */
    @Transaction
    suspend fun insertAndActivate(profile: VehicleProfile) {
        insert(profile.toEntity(position = lastPosition() + 1, active = false))
        setActive(profile.id)
    }

    /** Replaces the data of an existing car (its place and active flag stay) and optionally activates it. */
    @Transaction
    suspend fun replace(profile: VehicleProfile, activate: Boolean) {
        val stored = find(profile.id) ?: return
        update(profile.toEntity(position = stored.position, active = stored.active))
        if (activate) setActive(profile.id)
    }

    /** Deletes [id] unless it is the last car; the first remaining one takes over when [id] was the active one. */
    @Transaction
    suspend fun deleteKeepingOne(id: String): Boolean {
        val stored = find(id)
        if (stored == null || count() <= 1) return false
        delete(id)
        if (stored.active) firstId()?.let { setActive(it) }
        return true
    }
}
