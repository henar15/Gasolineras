package com.example.gasolineras.core.platform

import android.content.Context
import co.touchlab.kermit.Logger
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions

/** Native ads already loaded per list slot; they are reused during the session. */
class AndroidNativeAds(private val config: AdsConfig) {
    private val log = Logger.withTag("Ads")
    private val natives = mutableMapOf<Int, NativeAd>()
    private val pendingItems = mutableMapOf<Int, MutableList<(NativeAd) -> Unit>>()

    internal fun savedNative(gap: Int): NativeAd? = natives[gap]

    internal fun loadNative(context: Context, gap: Int, onLoaded: (NativeAd) -> Unit) {
        natives[gap]?.let {
            onLoaded(it)
            return
        }
        val waiting = pendingItems[gap]
        if (waiting != null) {
            waiting += onLoaded
            return
        }
        pendingItems[gap] = mutableListOf(onLoaded)
        AdLoader.Builder(context, config.nativeUnitId)
            .forNativeAd { ad ->
                natives.put(gap, ad)?.destroy()
                pendingItems.remove(gap)?.forEach { it(ad) }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    log.w { "Native ad failed to load: ${error.code} ${error.message}" }
                    pendingItems.remove(gap)
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build()
            )
            .build()
            .loadAd(AdRequest.Builder().build())
    }

    /** When the Activity is closed: native ads hold on to views and memory. */
    fun release() {
        natives.values.forEach { it.destroy() }
        natives.clear()
        pendingItems.clear()
    }
}
