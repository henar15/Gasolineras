package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// ---------------------------------------------------------------------------
// Ads (Android: AdMob). Discreet, in the style of the app and ALWAYS with the "Ad" label: disguising them as content
// breaks the AdMob policy. If there is no ad (no consent, no network, no inventory or on iOS) they take no space.
// ---------------------------------------------------------------------------

/** true when ads can already be requested (there is consent and AdMob is ready). */
@Composable
expect fun adsAvailable(): Boolean

/** Banner adaptive to the available width. */
@Composable
expect fun BannerAd(modifier: Modifier = Modifier)

/**
 * Card-shaped native ad, to interleave in the list. [slot] identifies its position: when passing by again the same ad
 * is reused instead of requesting another one.
 */
@Composable
expect fun NativeAdSlot(gap: Int, modifier: Modifier = Modifier)

/**
 * Opens the ads privacy form (GDPR). null if the consent form does not require offering this option in the app.
 */
@Composable
expect fun rememberAdsPrivacy(): (() -> Unit)?
