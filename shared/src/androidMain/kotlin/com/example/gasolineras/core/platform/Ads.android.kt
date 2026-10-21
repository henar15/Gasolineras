package com.example.gasolineras.core.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import co.touchlab.kermit.Logger
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.ad_label
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Consent (UMP, mandatory in the EEA) and AdMob lifecycle. Until the user answers the form (or already answered in a
 * previous session) AdMob is not initialized and no ads are requested.
 */
object Ads {
    private val _ready = MutableStateFlow(false)
    val readyOnes: StateFlow<Boolean> = _ready.asStateFlow()

    private val _privacyRequired = MutableStateFlow(false)
    val privacyRequired: StateFlow<Boolean> = _privacyRequired.asStateFlow()

    private val log = Logger.withTag("Ads")

    private var initializing = false

    /** Native ads already loaded per list slot: they are reused during the session. */
    private val natives = mutableMapOf<Int, NativeAd>()
    private val pendingItems = mutableMapOf<Int, MutableList<(NativeAd) -> Unit>>()

    fun start(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) log.w { "Consent form: ${error.errorCode} ${error.message}" }
                    refresh(activity, info)
                }
            },
            { error ->
                // Without a GDPR form published in AdMob (or without network) there is no consent and no ads in the
                // EEA.
                log.w { "Consent not available: ${error.errorCode} ${error.message}" }
                refresh(activity, info)
            }
        )
        // With consent from a previous session we can start without waiting for the network.
        refresh(activity, info)
    }

    fun showPrivacy(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            refresh(activity, UserMessagingPlatform.getConsentInformation(activity))
        }
    }

    private fun refresh(activity: Activity, info: ConsentInformation) {
        _privacyRequired.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        log.i { "Consent: status=${info.consentStatus} canRequestAds=${info.canRequestAds()}" }
        if (!info.canRequestAds() || initializing) return
        initializing = true
        val app = activity.applicationContext
        // Google recommends initializing off the main thread.
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(app) { _ready.value = true }
        }
    }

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
        AdLoader.Builder(context, AndroidAppConfig.ads.nativeUnitId)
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

private fun Context.activityRef(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activityRef()
    else -> null
}

@Composable
actual fun rememberAdsPrivacy(): (() -> Unit)? {
    val required by Ads.privacyRequired.collectAsState()
    val activity = LocalContext.current.activityRef()
    return if (required && activity != null) {
        remember(activity) { { Ads.showPrivacy(activity) } }
    } else {
        null
    }
}

@Composable
actual fun adsAvailable(): Boolean = Ads.readyOnes.collectAsState().value

// ------------------------------------------------------------------ banner

@Composable
actual fun BannerAd(modifier: Modifier) {
    val readyOnes by Ads.readyOnes.collectAsState()
    if (!readyOnes) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth.value.toInt()
        val context = LocalContext.current
        var loaded by remember(width) { mutableStateOf(false) }
        val size = remember(width) { AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, width) }
        val view = remember(width) {
            AdView(context).apply {
                adUnitId = AndroidAppConfig.ads.bannerUnitId
                setAdSize(size)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        loaded = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(view) { onDispose { view.destroy() } }
        Column {
            AnimatedVisibility(visible = loaded, enter = fadeIn() + expandVertically()) {
                Text(
                    stringResource(Res.string.ad_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            // No height until there is an ad: if none arrives, no empty gap is left.
            AndroidView(
                factory = { view },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (loaded) size.height.dp else 0.dp)
            )
        }
    }
}

// ------------------------------------------------------------------ native

/** Theme colors that the native view (Views, not Compose) needs. */
private data class NativeAdColors(
    val text: Int,
    val secondary: Int,
    val labelBackground: Int,
    val labelText: Int,
    val actionBackground: Int,
    val actionText: Int
)

@Composable
actual fun NativeAdSlot(gap: Int, modifier: Modifier) {
    val readyOnes by Ads.readyOnes.collectAsState()
    if (!readyOnes) return
    val context = LocalContext.current
    var savedAd by remember(gap) { mutableStateOf(Ads.savedNative(gap)) }
    LaunchedEffect(gap) {
        if (savedAd == null) Ads.loadNative(context, gap) { savedAd = it }
    }
    val ad = savedAd ?: return
    val adLabel = stringResource(Res.string.ad_label)

    val scheme = MaterialTheme.colorScheme
    val colors = NativeAdColors(
        text = scheme.onSurface.toArgb(),
        secondary = scheme.onSurfaceVariant.toArgb(),
        labelBackground = scheme.tertiaryContainer.toArgb(),
        labelText = scheme.onTertiaryContainer.toArgb(),
        actionBackground = scheme.primary.toArgb(),
        actionText = scheme.onPrimary.toArgb()
    )
    // Same shape and background as the station cards, but with a clearly visible "Ad" label.
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLow)
    ) {
        AndroidView(
            factory = { ctx -> NativeTemplate(ctx, adLabel).view },
            update = { (it.tag as NativeTemplate).show(ad, colors) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Compact template (no large image): icon, title, text and button, like a list row. */
private class NativeTemplate(context: Context, adLabel: String) {
    /** NativeAdView is final: the template wraps it and keeps it in its tag. */
    val view = NativeAdView(context).also { it.tag = this }
    private val dp = context.resources.displayMetrics.density
    private val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams((40 * dp).toInt(), (40 * dp).toInt()).apply {
            marginEnd = (12 * dp).toInt()
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        background = GradientDrawable().apply { cornerRadius = 10 * dp }
    }
    private val label = TextView(context).apply {
        text = adLabel
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.DEFAULT_BOLD
        setPadding((6 * dp).toInt(), (1 * dp).toInt(), (6 * dp).toInt(), (1 * dp).toInt())
    }
    private val title = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = (6 * dp).toInt()
        }
    }
    private val bodyContent = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
    }
    private val action = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        gravity = Gravity.CENTER
        setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = (12 * dp).toInt()
        }
    }

    init {
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label)
            addView(title)
        }
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(header)
            addView(bodyContent)
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // Gap at the top right for the AdChoices icon drawn by the SDK.
            setPadding((14 * dp).toInt(), (10 * dp).toInt(), (22 * dp).toInt(), (10 * dp).toInt())
            addView(icon)
            addView(texts)
            addView(action)
        }
        view.addView(row)
        view.headlineView = title
        view.bodyView = bodyContent
        view.iconView = icon
        view.callToActionView = action
    }

    fun show(ad: NativeAd, c: NativeAdColors) {
        title.text = ad.headline
        title.setTextColor(c.text)
        bodyContent.text = ad.body
        bodyContent.setTextColor(c.secondary)
        bodyContent.visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
        label.setTextColor(c.labelText)
        label.background = GradientDrawable().apply {
            cornerRadius = 50 * dp
            setColor(c.labelBackground)
        }
        val image = ad.icon?.drawable
        icon.setImageDrawable(image)
        icon.visibility = if (image == null) View.GONE else View.VISIBLE
        action.text = ad.callToAction
        action.setTextColor(c.actionText)
        action.background = GradientDrawable().apply {
            cornerRadius = 50 * dp
            setColor(c.actionBackground)
        }
        action.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
        view.setNativeAd(ad)
    }
}
