package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Ads: there is no ad network on web yet. They take no space.

@Composable
actual fun adsAvailable(): Boolean = false

@Composable
actual fun BannerAd(modifier: Modifier) = Unit

@Composable
actual fun NativeAdSlot(gap: Int, modifier: Modifier) = Unit

@Composable
actual fun rememberAdsPrivacy(): (() -> Unit)? = null
