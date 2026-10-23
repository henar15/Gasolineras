package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.database.ReadFailureMonitor
import com.example.gasolineras.core.database.reading
import com.example.gasolineras.core.database.writing
import com.example.gasolineras.core.domain.INITIAL_PROFILE_NAME
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.utils.IdGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart

/**
 * Car profiles in the database. The default car is created before the first value reaches anyone (and only when the
 * table is empty), so [profiles] never emits an empty list.
 */
class ProfilesRepositoryImpl(
    private val dao: ProfileDao,
    private val ids: IdGenerator,
    monitor: ReadFailureMonitor = ReadFailureMonitor()
) : ProfilesRepository {

    override val profiles: Flow<Profiles> = dao.observeAll()
        .onStart { writing { dao.seedIfEmpty(defaultProfile()) } }
        .mapNotNull { rows -> rows.toProfiles() }
        .reading("cars", monitor) { unreadable }
        .distinctUntilChanged()

    /**
     * The default car offered when the cars cannot be read. One instance for the whole app, so every screen agrees on
     * its id; it is never stored.
     */
    private val unreadable: Profiles by lazy {
        val profile = initialProfile(Vehicle(), ids.next())
        Profiles(listOf(profile), profile.id)
    }

    override suspend fun activate(id: String) = writing { dao.activate(id) }

    override suspend fun createAndActivate(
        name: String,
        type: VehicleType,
        vehicle: Vehicle,
        search: SearchPreferences
    ): String {
        val profile = VehicleProfile(ids.next(), sanitizeName(name), type, vehicle, search)
        writing { dao.insertAndActivate(profile) }
        return profile.id
    }

    override suspend fun refresh(profile: VehicleProfile) =
        writing { dao.replace(profile.copy(name = sanitizeName(profile.name)), activate = false) }

    override suspend fun refreshAndActivate(profile: VehicleProfile) =
        writing { dao.replace(profile.copy(name = sanitizeName(profile.name)), activate = true) }

    override suspend fun delete(id: String): Boolean = writing { dao.deleteKeepingOne(id) }

    private fun defaultProfile() = initialProfile(Vehicle(), ids.next()).toEntity(position = 0, active = true)

    private fun sanitizeName(name: String) =
        name.trim().take(MAX_PROFILE_NAME_LENGTH).ifBlank { INITIAL_PROFILE_NAME }

    private fun List<ProfileEntity>.toProfiles(): Profiles? {
        if (isEmpty()) return null
        val active = firstOrNull { it.active } ?: first()
        return Profiles(map { it.toDomain() }, active.id)
    }
}
