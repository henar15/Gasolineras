package com.example.gasolineras.testing

import com.example.gasolineras.features.favorites.data.FavoriteDao
import com.example.gasolineras.features.favorites.data.FavoriteEntity
import com.example.gasolineras.features.garage.data.ProfileDao
import com.example.gasolineras.features.garage.data.ProfileEntity
import com.example.gasolineras.features.garage.data.RefuelDao
import com.example.gasolineras.features.garage.data.RefuelEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

private const val MALFORMED = "database disk image is malformed"

/** In-memory DAO whose read fails while [broken] is set, as Room does with a corrupt file, and works once fixed. */
class SwitchableFavoriteDao : FavoriteDao {
    var broken = false
    val rows = MutableStateFlow<List<FavoriteEntity>>(emptyList())

    override fun observeAll(): Flow<List<FavoriteEntity>> = flow {
        check(!broken) { MALFORMED }
        emitAll(rows)
    }

    override suspend fun count(id: String): Int = rows.value.count { it.id == id }
    override suspend fun insert(favorite: FavoriteEntity) = rows.update { it + favorite }
    override suspend fun update(favorite: FavoriteEntity) =
        rows.update { list -> list.map { if (it.id == favorite.id) favorite else it } }

    override suspend fun delete(id: String) = rows.update { list -> list.filter { it.id != id } }
}

/** Same as [SwitchableFavoriteDao] for refuels. */
class SwitchableRefuelDao : RefuelDao {
    var broken = false
    val rows = MutableStateFlow<List<RefuelEntity>>(emptyList())

    override fun observeAll(): Flow<List<RefuelEntity>> = flow {
        check(!broken) { MALFORMED }
        emitAll(rows)
    }

    override suspend fun insert(refuel: RefuelEntity) = rows.update { it + refuel }
    override suspend fun delete(id: String) = rows.update { list -> list.filter { it.id != id } }
}

/** While [broken] is set, both the read and the table check behind the default car's seeding fail. */
class SwitchableProfileDao : ProfileDao {
    var broken = false
    val rows = MutableStateFlow<List<ProfileEntity>>(emptyList())

    /** How many times the seeding asked whether the table is empty (one per attempt to start the read). */
    var countCalls = 0
        private set

    override fun observeAll(): Flow<List<ProfileEntity>> = flow {
        check(!broken) { MALFORMED }
        emitAll(rows)
    }

    override suspend fun count(): Int {
        countCalls++
        check(!broken) { MALFORMED }
        return rows.value.size
    }

    override suspend fun find(id: String): ProfileEntity? = rows.value.firstOrNull { it.id == id }
    override suspend fun lastPosition(): Int = rows.value.maxOfOrNull { it.position } ?: -1
    override suspend fun firstId(): String? = rows.value.minByOrNull { it.position }?.id
    override suspend fun insert(profile: ProfileEntity) =
        rows.update { list -> (list + profile).sortedBy { it.position } }

    override suspend fun update(profile: ProfileEntity) =
        rows.update { list -> list.map { if (it.id == profile.id) profile else it } }

    override suspend fun delete(id: String) = rows.update { list -> list.filter { it.id != id } }
    override suspend fun setActive(id: String) =
        rows.update { list -> list.map { it.copy(active = it.id == id) } }
}
