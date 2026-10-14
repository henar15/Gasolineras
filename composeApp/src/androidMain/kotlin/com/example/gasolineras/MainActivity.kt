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
import com.example.gasolineras.platform.Anuncios
import com.example.gasolineras.widget.GasolinerasWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Se incrementa cada vez que llega el acceso directo "Mas barata" (res/xml/shortcuts.xml). */
    private var peticionMasBarata by mutableIntStateOf(0)

    /** Se incrementa al tocar una notificacion de bajada de precio: abre las favoritas. */
    private var peticionFavoritas by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) procesar(intent)
        // Formulario de consentimiento (RGPD) si hace falta; despues se inicializa AdMob.
        Anuncios.iniciar(this)
        setContent {
            App(
                cacheDir = cacheDir.absolutePath,
                ajustesDir = filesDir.absolutePath,
                peticionMasBarata = peticionMasBarata,
                peticionFavoritas = peticionFavoritas,
                onResultados = { state ->
                    lifecycleScope.launch { GasolinerasWidget.actualizar(applicationContext, state) }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        procesar(intent)
    }

    override fun onDestroy() {
        // Un giro de pantalla no debe tirar los anuncios ya cargados; cerrar la app, si.
        if (isFinishing) Anuncios.liberar()
        super.onDestroy()
    }

    private fun procesar(intent: Intent?) {
        when (intent?.action) {
            ACCION_MAS_BARATA -> peticionMasBarata++
            ACCION_FAVORITAS -> peticionFavoritas++
        }
    }

    companion object {
        private const val ACCION_MAS_BARATA = "com.example.gasolineras.MAS_BARATA"
        const val ACCION_FAVORITAS = "com.example.gasolineras.FAVORITAS"
    }
}
