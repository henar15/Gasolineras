package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.koin.compose.koinInject

// ---------------------------------------------------------------------------
// Ads (Android: AdMob). Discreet, in the style of the app and ALWAYS with the "Ad" label: disguising them as content
// breaks the AdMob policy. If there is no ad (no consent, no network, no inventory or on iOS and web) they take no
// space. Whether ads may be requested is the [AdsController] state (`canRequestAds` and the SDK started): the formats
// disappear if consent is withdrawn.
// ---------------------------------------------------------------------------

/** true when ads can already be requested (there is consent and AdMob is ready). */
@Composable
fun adsAvailable(): Boolean = koinInject<AdsController>().state.collectAsState().value.ready

/** Banner adaptive to the available width. */
@Composable
expect fun BannerAd(modifier: Modifier = Modifier)

/**
 * Card-shaped native ad, to interleave in the list. [gap] identifies its position: when passing by again the same ad
 * is reused instead of requesting another one.
 */
@Composable
expect fun NativeAdSlot(gap: Int, modifier: Modifier = Modifier)

/**
 * Opens the ads privacy form (GDPR). null if the consent form does not require offering this option in the app.
 */
@Composable
fun rememberAdsPrivacy(): (() -> Unit)? {
    val controller = koinInject<AdsController>()
    val state by controller.state.collectAsState()
    return if (state.privacyOptionsRequired) remember(controller) { controller::showPrivacyOptions } else null
}
