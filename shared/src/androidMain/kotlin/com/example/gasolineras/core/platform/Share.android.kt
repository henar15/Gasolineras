package com.example.gasolineras.core.platform

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

// Android/iOS always have a share sheet: onCopy is never needed.
@Suppress("UnusedParameter")
@Composable
actual fun rememberShare(onCopy: () -> Unit): (text: String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            val sending = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(sending, null))
        }
    }
}
