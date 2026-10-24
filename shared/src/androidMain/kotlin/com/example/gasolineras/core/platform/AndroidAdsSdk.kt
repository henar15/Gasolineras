package com.example.gasolineras.core.platform

import android.app.Activity
import android.content.Context
import com.example.gasolineras.core.utils.runSuspendCatching
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * [AdsSdk] over Google UMP (consent) and the AdMob SDK.
 *
 * Without a message published in AdMob, UMP >= 3.0.0 reports `canRequestAds() == true`; the message is published
 * in R12e. Failures are thrown so [DefaultAdsController] logs them and keeps the last known state: nothing is
 * assumed when the consent update fails.
 *
 * UMP calls that need an [Activity] (and may show UI) run on the main thread; that UMP requires it is an
 * assumption, not something read in its documentation.
 *
 * The consent test tools ([AdsConfig.testDeviceId], [AdsConfig.forceEea] and the `reset()` that repeats the form
 * on every launch) are used only when [AdsConfig.debug] is set.
 */
class AndroidAdsSdk(
    private val context: Context,
    private val config: AdsConfig,
    private val tracker: AdsActivityTracker,
) : AdsSdk {
    private val info: ConsentInformation get() = UserMessagingPlatform.getConsentInformation(context)

    override fun cachedConsent(): ConsentSnapshot = snapshot()

    override suspend fun refreshConsent(): ConsentSnapshot = withContext(Dispatchers.Main) {
        val activity = requireActivity()
        if (config.debug && config.forceEea) info.reset()
        suspendCancellableCoroutine { cont ->
            info.requestConsentInfoUpdate(
                activity,
                requestParameters(activity),
                { cont.resume(Unit) },
                { error -> cont.resumeWithException(IllegalStateException(describe(error))) },
            )
        }
        suspendCancellableCoroutine { cont ->
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                cont.finish(error)
            }
        }
        snapshot()
    }

    override suspend fun showPrivacyOptions(): ConsentSnapshot = withContext(Dispatchers.Main) {
        val activity = requireActivity()
        suspendCancellableCoroutine { cont ->
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
                cont.finish(error)
            }
        }
        snapshot()
    }

    override suspend fun initialize(): Boolean {
        if (!config.enabled) return false
        // Google recommends initializing off the main thread.
        return runSuspendCatching {
            withContext(Dispatchers.IO) {
                suspendCancellableCoroutine { cont ->
                    MobileAds.initialize(context) { cont.resume(Unit) }
                }
            }
        }.isSuccess
    }

    private fun snapshot() = ConsentSnapshot(
        canRequestAds = info.canRequestAds(),
        privacyOptionsRequired =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED,
    )

    private fun requestParameters(activity: Activity): ConsentRequestParameters {
        val builder = ConsentRequestParameters.Builder()
        if (config.debug) {
            val debugSettings = ConsentDebugSettings.Builder(activity).apply {
                config.testDeviceId?.let { addTestDeviceHashedId(it) }
                if (config.forceEea) setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            }.build()
            builder.setConsentDebugSettings(debugSettings)
        }
        return builder.build()
    }

    private fun requireActivity(): Activity =
        tracker.current() ?: throw NoActivityException()

    private fun CancellableContinuation<Unit>.finish(error: FormError?) {
        if (error == null) resume(Unit) else resumeWithException(IllegalStateException(describe(error)))
    }

    private fun describe(error: FormError) = "${error.errorCode}/${error.message}"
}

/** The consent flow needs a live Activity and none is available; the controller logs it. */
class NoActivityException : IllegalStateException()
