package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.storage_read_retry
import org.jetbrains.compose.resources.stringResource

/** Widest the banner grows, so on tablets and landscape it stays a compact card instead of a full-width bar. */
private val BANNER_MAX_WIDTH = 480.dp

/**
 * Compact warning shown while the user's saved data cannot be used, with an optional retry action. It is a floating card: the
 * caller overlays it and decides where; it never blocks the content below.
 *
 * @param error what failed; its text comes from [asString].
 * @param onRetry the user asked to read the data again; null hides the button: retrying cannot help.
 */
@Composable
fun StorageReadBanner(error: AppError, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .widthIn(max = BANNER_MAX_WIDTH)
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = error.asString(),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp)
            )
            if (onRetry != null) {
                // TextButton already enforces the 48 dp minimum touch target.
                TextButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer)
                ) {
                    Text(stringResource(Res.string.storage_read_retry))
                }
            }
        }
    }
}
