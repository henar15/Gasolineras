package com.example.gasolineras.core.domain

import kotlinx.coroutines.flow.Flow

/**
 * The user's car profiles. There is always at least one and the active one exists in the list; observers never see a
 * state that breaks that. Writes throw [com.example.gasolineras.core.error.AppError.StorageFailure].
 *
 * Operations that used to be two calls ("create, then activate") are one here: every committed change is emitted, so
 * two writes in a row would show an in-between state (the new car not active yet) to whoever follows the active car.
 */
interface ProfilesRepository {
    /**
     * In the order the cars were created; the first value arrives once the default car exists. Reads never throw: if
     * the database cannot be read, the flow offers one default car (not stored) or keeps the last value, reports it in
     * [StorageReads] and, when a retry is requested there, creates the default car again if needed and reads again.
     */
    val profiles: Flow<Profiles>

    suspend fun activate(id: String)

    /** Creates a profile, makes it the active one and returns its id. */
    suspend fun createAndActivate(name: String, type: VehicleType, vehicle: Vehicle, search: SearchPreferences): String

    /** Stores the changes of an existing profile. Does nothing if it no longer exists. */
    suspend fun refresh(profile: VehicleProfile)

    /** Stores the changes of an existing profile and makes it the active one. */
    suspend fun refreshAndActivate(profile: VehicleProfile)

    /** false if it is the last one (one must always remain). */
    suspend fun delete(id: String): Boolean
}
