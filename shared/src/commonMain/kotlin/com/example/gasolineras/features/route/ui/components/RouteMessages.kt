package com.example.gasolineras.features.route.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.error.asString
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_computing
import com.example.gasolineras.resources.route_empty_text
import com.example.gasolineras.resources.route_empty_title
import com.example.gasolineras.resources.route_retry
import org.jetbrains.compose.resources.stringResource

/** Calculating the route and downloading the stations. */
@Composable
fun RouteComputing(modifier: Modifier = Modifier) {
    CenteredColumn(spacing = Spacing.group, modifier = modifier) {
        LoadingIndicator(Modifier.size(64.dp))
        Text(stringResource(Res.string.route_computing), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun RouteError(error: AppError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    CenteredColumn(spacing = Spacing.group, modifier = modifier) {
        Text(error.asString(), style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onRetry) { Text(stringResource(Res.string.route_retry)) }
    }
}

/** Before a destination is chosen. */
@Composable
fun RouteIdle(modifier: Modifier = Modifier) {
    CenteredColumn(spacing = Spacing.item, modifier = modifier) {
        Icon(
            AppIcons.Directions,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = stringResource(Res.string.route_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.route_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CenteredColumn(spacing: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.message),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterVertically)
    ) { content() }
}
