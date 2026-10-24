package com.example.gasolineras.core.platform

import co.touchlab.kermit.Logger
import com.example.gasolineras.core.utils.runSuspendCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the consent platform says right now. */
data class ConsentSnapshot(val canRequestAds: Boolean, val privacyOptionsRequired: Boolean)

data class AdsState(
    val canRequestAds: Boolean = false,
    val initialized: Boolean = false,
    val privacyOptionsRequired: Boolean = false
) {
    /** Ads may be requested: there is consent AND the SDK is up. Consent can be withdrawn later, so both are tracked. */
    val ready: Boolean get() = canRequestAds && initialized
}

/** Thin port over the platform ad and consent SDKs; everything with logic lives in [DefaultAdsController]. */
interface AdsSdk {
    /** Consent known without the network (a previous session). */
    fun cachedConsent(): ConsentSnapshot

    /** Updates the consent information and shows the form if one is required. Throws on failure. */
    suspend fun refreshConsent(): ConsentSnapshot

    /** Opens the privacy options form. Throws on failure. */
    suspend fun showPrivacyOptions(): ConsentSnapshot

    /**
     * Starts the ad SDK (off the main thread). Called at most once per process by the controller.
     * Returns `false` when the SDK could not start or ads are disabled by configuration.
     */
    suspend fun initialize(): Boolean
}

interface AdsController {
    val state: StateFlow<AdsState>

    /** Idempotent: only the first call per process does anything. */
    fun start()

    fun showPrivacyOptions()
}

class DefaultAdsController(private val sdk: AdsSdk, private val scope: CoroutineScope) : AdsController {
    private val _state = MutableStateFlow(AdsState())
    override val state: StateFlow<AdsState> = _state

    private var started = false

    /**
     * Whether the ad SDK start was already attempted. Once per process: an `initialize()` that returns `false` or
     * throws is not retried until the process restarts.
     */
    private var initializeRequested = false

    /** Serializes [start] and [showPrivacyOptions] so an older consent result cannot overwrite a newer one. */
    private val lock = Mutex()

    override fun start() {
        if (started) return
        started = true
        publish(sdk.cachedConsent())
        scope.launch {
            lock.withLock {
                initializeIfAllowed()
                runSuspendCatching { sdk.refreshConsent() }
                    .onSuccess { publish(it) }
                    .onFailure { Logger.withTag("Ads").w(it) { "Consent update failed; keeping the cached state" } }
                initializeIfAllowed()
            }
        }
    }

    override fun showPrivacyOptions() {
        scope.launch {
            lock.withLock {
                runSuspendCatching { sdk.showPrivacyOptions() }
                    .onSuccess { publish(it) }
                    .onFailure { Logger.withTag("Ads").w(it) { "Privacy options form failed" } }
                initializeIfAllowed()
            }
        }
    }

    private fun publish(snapshot: ConsentSnapshot) {
        _state.update {
            it.copy(
                canRequestAds = snapshot.canRequestAds,
                privacyOptionsRequired = snapshot.privacyOptionsRequired
            )
        }
    }

    /** The ad SDK starts once per process, the first time there is consent; it is not restarted when consent returns. */
    private suspend fun initializeIfAllowed() {
        if (initializeRequested || !_state.value.canRequestAds) return
        initializeRequested = true
        val initialized = runSuspendCatching { sdk.initialize() }
            .onFailure { Logger.withTag("Ads").w(it) { "Ad SDK initialization failed" } }
            .getOrDefault(false)
        if (initialized) _state.update { it.copy(initialized = true) }
    }
}

/** iOS and web: no ad network yet; never ready, no privacy option. */
object DisabledAdsController : AdsController {
    override val state: StateFlow<AdsState> = MutableStateFlow(AdsState())
    override fun start() = Unit
    override fun showPrivacyOptions() = Unit
}
