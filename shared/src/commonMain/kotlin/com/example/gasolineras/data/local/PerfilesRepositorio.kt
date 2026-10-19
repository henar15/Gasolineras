package com.example.gasolineras.data.local

import com.example.gasolineras.domain.model.MAX_PROFILE_NAME_LENGTH
import com.example.gasolineras.domain.model.INITIAL_PROFILE_NAME
import com.example.gasolineras.domain.model.VehicleProfile
import com.example.gasolineras.domain.model.Profiles
import com.example.gasolineras.domain.model.SearchPreferences
import com.example.gasolineras.domain.model.VehicleType
import com.example.gasolineras.domain.model.Vehicle
import com.example.gasolineras.domain.model.initialProfile
import com.example.gasolineras.ui.list.SortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import com.example.gasolineras.platform.moveReplacing
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Perfiles de coche en perfiles.json (carpeta de ajustes: sobrevive a "borrar caché").
 * La primera vez migra el coche que había en Ajustes.
 *
 * Escritura atómica: se escribe perfiles.json.tmp y se mueve encima con [moverReemplazando] (Android:
 * rename(2) vía File.renameTo, que también funciona en API 24-25; iOS: rename(2) de kotlinx-io). Si
 * falla, el fichero anterior queda intacto.
 *
 * Lectura tolerante: claves desconocidas se ignoran, enums desconocidos con valor por defecto se
 * corrigen, y un perfil que no se puede leer (p. ej. un combustible que esta versión no conoce) se
 * descarta sin tirar los demás. Si no queda ninguno, el fichero se aparta como
 * perfiles.json.corrupto-<epochMs> y se empieza de cero.
 */
class ProfilesRepository(
    directoryPath: String,
    legacyCar: Vehicle,
    private val newId: () -> String = { Random.nextLong().toULong().toString(36) },
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    private val dir = Path(directoryPath)
    private val fileRef = Path(directoryPath, "perfiles.json")
    private val temporary = Path(directoryPath, "perfiles.json.tmp")
    private val _profiles = MutableStateFlow(readOrMigrate(legacyCar))
    val profiles: StateFlow<Profiles> = _profiles.asStateFlow()

    fun activate(id: String) = change { if (it.items.any { p -> p.id == id }) it.copy(activeId = id) else it }

    fun create(name: String, type: VehicleType, vehicle: Vehicle, search: SearchPreferences): String {
        val id = newId()
        change { it.copy(items = it.items + VehicleProfile(id, reset(name), type, vehicle, search)) }
        return id
    }

    fun refresh(profile: VehicleProfile) = change { ps ->
        ps.copy(items = ps.items.map { if (it.id == profile.id) profile.copy(name = reset(profile.name)) else it })
    }

    /** false si es el último (siempre tiene que quedar uno). */
    fun delete(id: String): Boolean {
        val ps = _profiles.value
        if (ps.items.size <= 1 || ps.items.none { it.id == id }) return false
        change {
            val rest = it.items.filterNot { p -> p.id == id }
            it.copy(items = rest, activeId = if (it.activeId == id) rest.first().id else it.activeId)
        }
        return true
    }

    private fun reset(name: String) =
        name.trim().take(MAX_PROFILE_NAME_LENGTH).ifBlank { INITIAL_PROFILE_NAME }

    private fun change(change: (Profiles) -> Profiles) {
        _profiles.update(change)
        save(_profiles.value)
    }

    private fun readOrMigrate(legacy: Vehicle): Profiles {
        if (SystemFileSystem.exists(fileRef)) {
            val readValue = runCatching { decode(SystemFileSystem.source(fileRef).buffered().use { it.readString() }) }.getOrNull()
            if (readValue != null && readValue.items.isNotEmpty()) {
                val valid = if (readValue.items.any { it.id == readValue.activeId }) readValue else readValue.copy(activeId = readValue.items.first().id)
                return migrate(valid)
            }
            // Corrupto o vacío: se aparta (no se pierde en silencio, ni pisa uno apartado antes) y se empieza de cero.
            runCatching { moveReplacing(fileRef.toString(), Path(dir, "perfiles.json.corrupto-${nowMs()}").toString()) }
        }
        val initial = initialProfile(legacy, newId())
        return Profiles(listOf(initial), initial.id, CURRENT_VERSION).also { save(it) }
    }

    /** v1 -> v2: "Barata" era el orden por defecto y pasa a serlo "Mejor"; quien lo tenia sin elegir lo recibe. */
    private fun migrate(readValue: Profiles): Profiles {
        if (readValue.version >= CURRENT_VERSION) return readValue
        val migrated = readValue.copy(
            items = readValue.items.map {
                if (it.search.sortOrder == SortOrder.PRICE) it.copy(search = it.search.copy(sortOrder = SortOrder.BEST)) else it
            },
            version = CURRENT_VERSION
        )
        save(migrated)
        return migrated
    }

    private fun save(value: Profiles) {
        runCatching {
            SystemFileSystem.sink(temporary).buffered().use { it.writeString(json.encodeToString(Profiles.serializer(), value)) }
            moveReplacing(temporary.toString(), fileRef.toString())
        }
    }

    private companion object {
        const val CURRENT_VERSION = 2

        /** encodeDefaults: lo guardado no cambia si mañana cambian los valores por defecto del código. */
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }

        /** Perfil a perfil: uno ilegible se descarta. Sin lista o sin ninguno legible, Perfiles vacío. */
        fun decode(text: String): Profiles {
            val root = json.parseToJsonElement(text).jsonObject
            val items = (root["items"] as? JsonArray).orEmpty().mapNotNull { element ->
                runCatching { json.decodeFromJsonElement(VehicleProfile.serializer(), element) }.getOrNull()
            }
            val activeId = (root["activeId"] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
            val version = (root["version"] as? JsonPrimitive)?.intOrNull ?: 1
            return Profiles(items, activeId, version)
        }
    }
}
