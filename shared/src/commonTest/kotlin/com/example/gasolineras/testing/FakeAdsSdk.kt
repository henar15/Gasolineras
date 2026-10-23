package com.example.gasolineras.testing

import com.example.gasolineras.core.platform.AdsSdk
import com.example.gasolineras.core.platform.ConsentSnapshot
import kotlinx.coroutines.CompletableDeferred

class FakeAdsSdk(
    var cached: ConsentSnapshot = ConsentSnapshot(canRequestAds = false, privacyOptionsRequired = false),
    var afterRefresh: ConsentSnapshot = cached,
    var afterPrivacyOptions: ConsentSnapshot = afterRefresh
) : AdsSdk {
    var failRefresh = false
    var initializeResult = true
    var refreshCalls = 0
    var initializeCalls = 0
    var privacyOptionsCalls = 0

    /** When set, [refreshConsent] suspends until this is completed (to test cancellation and ordering). */
    var refreshGate: CompletableDeferred<Unit>? = null

    override fun cachedConsent() = cached

    override suspend fun refreshConsent(): ConsentSnapshot {
        refreshCalls++
        refreshGate?.await()
        if (failRefresh) error("consent update failed")
        return afterRefresh
    }

    override suspend fun showPrivacyOptions(): ConsentSnapshot {
        privacyOptionsCalls++
        return afterPrivacyOptions
    }

    override suspend fun initialize(): Boolean {
        initializeCalls++
        return initializeResult
    }
}
