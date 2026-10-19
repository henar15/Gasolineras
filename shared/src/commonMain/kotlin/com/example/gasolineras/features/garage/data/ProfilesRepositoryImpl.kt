package com.example.gasolineras.features.garage.data

import com.example.gasolineras.core.domain.INITIAL_PROFILE_NAME
import com.example.gasolineras.core.domain.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.core.domain.Profiles
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.Vehicle
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.initialProfile
import com.example.gasolineras.core.platform.moveReplacing
import com.example.gasolineras.core.utils.IdGenerator
import com.example.gasolineras.features.garage.domain.ProfilesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Car profiles in profiles.json (settings folder: survives "clear cache").
 *
 * Atomic write: profiles.json.tmp is written and moved on top with [moveReplacing] (Android: rename(2) via
 * File.renameTo, which also works on API 24-25; iOS: rename(2) from kotlinx-io). If it fails, the previous file stays
 * intact.
 *
 * Tolerant reading: unknown keys are ignored, unknown enums with a default value are coerced, and a profile that
 * cannot be read (e.g. a fuel this version does not know) is dropped without taking the others down. If none is left,
 * the file is set aside as profiles.json.corrupt-<epochMs> and a fresh start is made.
 */
class ProfilesRepositoryImpl(
    directoryPath: String,
    private val ids: IdGenerator,
    private val clock: Clock
) : ProfilesRepository {
    private val dir = Path(directoryPath)
    private val fileRef = Path(directoryPath, "profiles.json")
    private val temporary = Path(directoryPath, "profiles.json.tmp")
    private val _profiles = MutableStateFlow(load())
    override val profiles: StateFlow<Profiles> = _profiles.asStateFlow()

    override fun activate(id: String) = change { if (it.items.any { p -> p.id == id }) it.copy(activeId = id) else it }

    override fun create(name: String, type: VehicleType, vehicle: Vehicle, search: SearchPreferences): String {
        val id = ids.next()
        change { it.copy(items = it.items + VehicleProfile(id, sanitizeName(name), type, vehicle, search)) }
        return id
    }

    override fun refresh(profile: VehicleProfile) = change { ps ->
        ps.copy(items = ps.items.map { if (it.id == profile.id) profile.copy(name = sanitizeName(profile.name)) else it })
    }

    /** false if it is the last one (one must always remain). */
    override fun delete(id: String): Boolean {
        val ps = _profiles.value
        if (ps.items.size <= 1 || ps.items.none { it.id == id }) return false
        change {
            val rest = it.items.filterNot { p -> p.id == id }
            it.copy(items = rest, activeId = if (it.activeId == id) rest.first().id else it.activeId)
        }
        return true
    }

    private fun sanitizeName(name: String) =
        name.trim().take(MAX_PROFILE_NAME_LENGTH).ifBlank { INITIAL_PROFILE_NAME }

    private fun change(change: (Profiles) -> Profiles) {
        _profiles.update(change)
        save(_profiles.value)
    }

    private fun load(): Profiles {
        if (SystemFileSystem.exists(fileRef)) {
            val readValue = runCatching { decode(SystemFileSystem.source(fileRef).buffered().use { it.readString() }) }.getOrNull()
            if (readValue != null && readValue.items.isNotEmpty()) {
                val valid = if (readValue.items.any { it.id == readValue.activeId }) readValue else readValue.copy(activeId = readValue.items.first().id)
                return valid
            }
            // Corrupt or empty: set aside (not lost silently, nor does it overwrite one set aside before) and a fresh
            // start is made.
            val setAside = Path(dir, "profiles.json.corrupt-${clock.now().toEpochMilliseconds()}")
            runCatching { moveReplacing(fileRef.toString(), setAside.toString()) }
        }
        val initial = initialProfile(Vehicle(), ids.next())
        return Profiles(listOf(initial), initial.id).also { save(it) }
    }

    private fun save(value: Profiles) {
        runCatching {
            SystemFileSystem.sink(temporary).buffered().use { it.writeString(json.encodeToString(Profiles.serializer(), value)) }
            moveReplacing(temporary.toString(), fileRef.toString())
        }
    }

    private companion object {
        /** encodeDefaults: what is stored does not change if the code default values change tomorrow. */
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }

        /**
         * Profile by profile: an unreadable one is dropped. Without a list or with none readable, empty Profiles.
         */
        fun decode(text: String): Profiles {
            val root = json.parseToJsonElement(text).jsonObject
            val items = (root["items"] as? JsonArray).orEmpty().mapNotNull { element ->
                runCatching { json.decodeFromJsonElement(VehicleProfile.serializer(), element) }.getOrNull()
            }
            val activeId = (root["activeId"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
            return Profiles(items, activeId)
        }
    }
}
