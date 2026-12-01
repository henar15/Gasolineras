package com.example.gasolineras.features.explore.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.area_search
import com.example.gasolineras.resources.area_searching
import org.jetbrains.compose.resources.stringResource

/**
 * "Search this area" as an asynchronous button: when tapped the text fades and the pill compacts into a circle; if
 * the load drags on, the magnifier transforms into a LoadingIndicator.
 */
@Composable
internal fun SearchAreaPill(compact: Boolean, loading: Boolean, onClick: () -> Unit) {
    val expressive = remember { MotionScheme.expressive() }
    // 40 dp tall: with 8 dp on each side of the 24 dp gap an exact circle remains.
    val searchingDescription = stringResource(Res.string.area_searching)
    val start by animateDpAsState(if (compact) 8.dp else 12.dp, expressive.fastSpatialSpec())
    val end by animateDpAsState(if (compact) 8.dp else 16.dp, expressive.fastSpatialSpec())
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 40.dp)
                .floatingGlass(CircleShape, 3.dp)
                .clickable(enabled = !compact, role = Role.Button, onClick = onClick)
                .semantics { if (compact) contentDescription = searchingDescription }
                .padding(start = start, end = end)
        ) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = loading,
                    transitionSpec = { loadIconCrossfade(expressive) },
                    contentAlignment = Alignment.Center
                ) { c ->
                    if (c) {
                        LoadingIndicator(Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            AnimatedVisibility(
                visible = !compact,
                enter = fadeIn(expressive.defaultEffectsSpec()) +
                    expandHorizontally(expressive.fastSpatialSpec(), expandFrom = Alignment.Start),
                exit = fadeOut(expressive.fastEffectsSpec()) +
                    shrinkHorizontally(expressive.fastSpatialSpec(), shrinkTowards = Alignment.Start)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(Spacing.item))
                    Text(
                        stringResource(Res.string.area_search),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
