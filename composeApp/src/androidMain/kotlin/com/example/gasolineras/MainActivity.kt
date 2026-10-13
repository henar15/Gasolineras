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
import com.example.gasolineras.widget.GasolinerasWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Se incrementa cada vez que llega el acceso directo "Mas barata" (res/xml/shortcuts.xml). */
    private var peticionMasBarata by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) procesar(intent)
        setContent {
            App(
                cacheDir = cacheDir.absolutePath,
                ajustesDir = filesDir.absolutePath,
                peticionMasBarata = peticionMasBarata,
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

    private fun procesar(intent: Intent?) {
        if (intent?.action == ACCION_MAS_BARATA) peticionMasBarata++
    }

    private companion object {
        const val ACCION_MAS_BARATA = "com.example.gasolineras.MAS_BARATA"
    }
}
