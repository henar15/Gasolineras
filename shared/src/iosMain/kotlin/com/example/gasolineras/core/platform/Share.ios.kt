package com.example.gasolineras.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

// Android/iOS always have a share sheet: onCopy is never needed.
@Suppress("UnusedParameter")
@Composable
actual fun rememberShare(onCopy: () -> Unit): (text: String) -> Unit = remember {
    { text ->
        val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        UIApplication.sharedApplication.keyWindow?.rootViewController
            ?.presentViewController(sheet, animated = true, completion = null)
    }
}
