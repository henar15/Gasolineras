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

    /** Se incrementa cada vez que llega el acceso directo "Mas barata" (res/xml/shortcuts.xml). */
    private var cheapestRequest by mutableIntStateOf(0)

    /** Se incrementa al tocar una notificacion de bajada de precio: abre las favoritas. */
    private var favoritesRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) process(intent)
        // Formulario de consentimiento (RGPD) si hace falta; despues se inicializa AdMob.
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
        // Un giro de pantalla no debe tirar los anuncios ya cargados; cerrar la app, si.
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
