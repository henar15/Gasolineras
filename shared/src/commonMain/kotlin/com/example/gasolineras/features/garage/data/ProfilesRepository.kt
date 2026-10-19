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
 * Perfiles de coche en perfiles.json (carpeta de ajustes: sobrevive a "borrar caché").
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
    private val newId: () -> String = { Random.nextLong().toULong().toString(36) },
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    private val dir = Path(directoryPath)
    private val fileRef = Path(directoryPath, "perfiles.json")
    private val temporary = Path(directoryPath, "perfiles.json.tmp")
    private val _profiles = MutableStateFlow(load())
    val profiles: StateFlow<Profiles> = _profiles.asStateFlow()

    fun activate(id: String) = change { if (it.items.any { p -> p.id == id }) it.copy(activeId = id) else it }

    fun create(name: String, type: VehicleType, vehicle: Vehicle, search: SearchPreferences): String {
        val id = newId()
        change { it.copy(items = it.items + VehicleProfile(id, sanitizeName(name), type, vehicle, search)) }
        return id
    }

    fun refresh(profile: VehicleProfile) = change { ps ->
        ps.copy(items = ps.items.map { if (it.id == profile.id) profile.copy(name = sanitizeName(profile.name)) else it })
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
            // Corrupto o vacío: se aparta (no se pierde en silencio, ni pisa uno apartado antes) y se empieza de cero.
            runCatching { moveReplacing(fileRef.toString(), Path(dir, "perfiles.json.corrupto-${nowMs()}").toString()) }
        }
        val initial = initialProfile(Vehicle(), newId())
        return Profiles(listOf(initial), initial.id).also { save(it) }
    }

    private fun save(value: Profiles) {
        runCatching {
            SystemFileSystem.sink(temporary).buffered().use { it.writeString(json.encodeToString(Profiles.serializer(), value)) }
            moveReplacing(temporary.toString(), fileRef.toString())
        }
    }

    private companion object {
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
            return Profiles(items, activeId)
        }
    }
}
