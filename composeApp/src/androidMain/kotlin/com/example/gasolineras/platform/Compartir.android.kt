package com.example.gasolineras.platform

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberCompartir(): (texto: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { texto ->
            val envio = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, texto)
            }
            context.startActivity(Intent.createChooser(envio, null))
        }
    }
}
