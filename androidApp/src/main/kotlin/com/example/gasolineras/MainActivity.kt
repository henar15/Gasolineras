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
import com.example.gasolineras.core.platform.Ads
import com.example.gasolineras.core.platform.AppIntentActions
import com.example.gasolineras.widget.GasolinerasWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Incremented every time the "Cheapest" shortcut arrives (res/xml/shortcuts.xml). */
    private var cheapestRequest by mutableIntStateOf(0)

    /** Incremented when tapping a price-drop notification: opens the favorites. */
    private var favoritesRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) process(intent)
        // Consent form (GDPR) if needed; AdMob is initialized afterwards.
        Ads.start(this)
        setContent {
            App(
                cacheDir = cacheDir.absolutePath,
                settingsDir = filesDir.absolutePath,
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
        if (isFinishing) Ads.release()
        super.onDestroy()
    }

    private fun process(intent: Intent?) {
        when (intent?.action) {
            AppIntentActions.CHEAPEST -> cheapestRequest++
            AppIntentActions.FAVORITES -> favoritesRequest++
        }
    }
}
