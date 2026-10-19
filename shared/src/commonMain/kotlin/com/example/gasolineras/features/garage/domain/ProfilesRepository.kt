package com.example.gasolineras.features.garage.domain

import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import kotlinx.coroutines.flow.StateFlow

/** The user's car profiles. There is always at least one and the active one exists in the list. */
interface ProfilesRepository {
    val profiles: StateFlow<Profiles>

    fun activate(id: String)

    /** Creates a profile and returns its id. */
    fun create(name: String, type: VehicleType, vehicle: Vehicle, search: SearchPreferences): String

    fun refresh(profile: VehicleProfile)

    /** false if it is the last one (one must always remain). */
    fun delete(id: String): Boolean
}
