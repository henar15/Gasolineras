package com.example.gasolineras.features.garage.ui

import androidx.lifecycle.SavedStateHandle
import com.example.gasolineras.core.domain.VehicleProfile
import kotlinx.serialization.json.Json

/**
 * Keeps the car editor's draft in the saved state of its navigation entry, so it comes back if the system kills the
 * process while the user is editing. The draft travels as JSON because a [SavedStateHandle] only holds simple values.
 */
internal class EditorDraftStore(private val savedState: SavedStateHandle) {

    /** The saved draft, if there is one that can be read and is about the car [carId]; otherwise null. */
    fun restore(carId: String): VehicleProfile? {
        val text = savedState.get<String>(KEY) ?: return null
        val draft = try {
            json.decodeFromString<VehicleProfile>(text)
        } catch (_: IllegalArgumentException) {
            // SerializationException included: a saved state that cannot be read is the same as none.
            null
        }
        return draft?.takeIf { it.id == carId }
    }

    fun save(draft: VehicleProfile) {
        savedState[KEY] = json.encodeToString(draft)
    }

    /** The editor is done: the saved draft is no longer wanted. */
    fun clear() {
        savedState.remove<String>(KEY)
    }

    private companion object {
        /** Where the draft is kept in the saved state. */
        const val KEY = "profile_editor_draft"
        val json = Json { ignoreUnknownKeys = true }
    }
}
