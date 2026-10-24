package com.example.gasolineras

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.example.gasolineras.core.platform.AdsController
import com.example.gasolineras.core.platform.AndroidNativeAds
import com.example.gasolineras.core.platform.AppIntentActions
import com.example.gasolineras.widget.GasolinerasWidget
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val ads: AdsController by inject()
    private val nativeAds: AndroidNativeAds by inject()

    /** Incremented every time the "Cheapest" shortcut arrives (res/xml/shortcuts.xml). */
    private var cheapestRequest by mutableIntStateOf(0)

    /** Incremented when tapping a price-drop notification: opens the favorites. */
    private var favoritesRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) process(intent)
        // Consent form (GDPR) if needed; AdMob is initialized afterwards.
        ads.start()
        setContent {
            App(
                cheapestRequest = cheapestRequest,
                favoritesRequest = favoritesRequest,
                onResults = { state ->
                    lifecycleScope.launch { GasolinerasWidget.refresh(applicationContext, state) }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        process(intent)
    }

    override fun onDestroy() {
        // A screen rotation must not throw away the ads already loaded; closing the app must.
        if (isFinishing) nativeAds.release()
        super.onDestroy()
    }

    private fun process(intent: Intent?) {
        when (intent?.action) {
            AppIntentActions.CHEAPEST -> cheapestRequest++
            AppIntentActions.FAVORITES -> favoritesRequest++
        }
    }
}
