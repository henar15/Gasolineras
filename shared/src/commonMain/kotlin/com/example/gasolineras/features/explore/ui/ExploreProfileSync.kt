package com.example.gasolineras.features.explore.ui

import com.example.gasolineras.core.domain.Filters
import com.example.gasolineras.core.domain.ProfilesRepository
import com.example.gasolineras.core.domain.SearchPreferences
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.domain.VehicleType
import com.example.gasolineras.core.domain.preferencesOf
import com.example.gasolineras.core.domain.shouldReturnToProfile
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.toAppError
import com.example.gasolineras.core.utils.runSuspendCatching
import com.example.gasolineras.features.explore.domain.PendingSave
import com.example.gasolineras.features.explore.domain.ProfileChange
import com.example.gasolineras.features.explore.domain.profileChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Coordinates the active vehicle profile with Explore's temporary search filters and background timeout.
 */
internal class ExploreProfileSync(
    private val profiles: ProfilesRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val currentFilters: () -> Filters,
    private val onApplyProfile: (VehicleProfile) -> Unit,
    private val onUpdateVehicle: (VehicleProfile) -> Unit,
    private val onError: (AppError) -> Unit
) {
    /** Last applied profile: lives here so rotating does not re-apply the profile and wipe what was explored. */
    private var appliedProfile: VehicleProfile? = null

    /** What the "Unsaved changes" bar has just saved; consumed by the next profile sync. */
    private var pendingSave: PendingSave? = null

    /** When the app went to the background; null while it is in the foreground. */
    private var exitMs: Long? = null

    /**
     * Follows the active profile: if the profile or its preferences change, it is applied fully (text, area and
     * detail included); if only the car changes, or it comes from a bar save, the car is updated without touching what
     * the user is exploring.
     */
    fun syncProfile(profile: VehicleProfile) {
        val saved = pendingSave
        // Always consumed: a mark that does not match (e.g. a save that changed nothing and emitted nothing) must not
        // slip into a later profile change.
        pendingSave = null
        when (profileChange(appliedProfile, profile, saved)) {
            ProfileChange.APPLY -> {
                appliedProfile = profile
                onApplyProfile(profile)
            }
            ProfileChange.VEHICLE_ONLY -> {
                appliedProfile = profile
                onUpdateVehicle(profile)
            }
            ProfileChange.NONE -> appliedProfile = profile
        }
    }

    fun activateProfile(id: String) = writeProfiles { profiles.activate(id) }

    fun saveToProfile(id: String) {
        val saved = preferencesOf(currentFilters())
        var marker: PendingSave? = null
        writeProfiles(marker = { marker }) {
            val profile = profiles.profiles.first().items.firstOrNull { it.id == id } ?: return@writeProfiles
            marker = markSaved(id, saved)
            profiles.refreshAndActivate(profile.copy(search = saved))
        }
    }

    fun saveAsNew(name: String, type: VehicleType) {
        val saved = preferencesOf(currentFilters())
        var marker: PendingSave? = null
        writeProfiles(marker = { marker }) {
            marker = markSaved(null, saved)
            profiles.createAndActivate(name, type, profiles.profiles.first().active.vehicle, saved)
        }
    }

    fun restoreProfile() {
        scope.launch {
            val active = profiles.profiles.first().active
            appliedProfile = active
            pendingSave = null
            onApplyProfile(active)
        }
    }

    fun markAppStopped() {
        exitMs = clock.now().toEpochMilliseconds()
    }

    fun returnFromBackground() {
        val away = shouldReturnToProfile(exitMs, clock.now().toEpochMilliseconds())
        exitMs = null
        if (away) restoreProfile()
    }

    /**
     * Announces that [search] is going to be saved into profile [id] (null = a new one) BEFORE writing to the
     * repository: that way the profile change that arrives afterwards only updates the car and does not wipe what the
     * user is exploring.
     */
    private fun markSaved(id: String?, search: SearchPreferences): PendingSave =
        PendingSave(id, search).also { pendingSave = it }

    /**
     * Runs a change to the profiles. If it fails, nothing was saved: the "saved" announcement is dropped (the next
     * change of profile is a real one) and the error reaches the state like any other.
     */
    private fun writeProfiles(marker: () -> PendingSave? = { null }, change: suspend () -> Unit) {
        scope.launch {
            runSuspendCatching { change() }.onFailure { e ->
                val failed = marker()
                if (failed != null && pendingSave === failed) pendingSave = null
                onError(e.toAppError())
            }
        }
    }
}
