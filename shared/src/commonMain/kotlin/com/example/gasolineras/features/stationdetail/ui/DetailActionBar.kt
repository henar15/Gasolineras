package com.example.gasolineras.features.stationdetail.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Station
import com.example.gasolineras.core.platform.rememberBrowser
import com.example.gasolineras.core.platform.rememberShare
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.core.utils.formatPrice
import com.example.gasolineras.core.utils.titleFormat
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.detail_directions
import com.example.gasolineras.resources.detail_favorite
import com.example.gasolineras.resources.detail_favorite_off
import com.example.gasolineras.resources.detail_favorite_on
import com.example.gasolineras.resources.detail_share
import com.example.gasolineras.resources.detail_share_price
import org.jetbrains.compose.resources.stringResource

// --------------------------------------------------------- bottom bar

@Composable
internal fun ActionBar(
    station: Station,
    name: String,
    address: String,
    fuel: FuelType,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onShareCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val texts = LocalFormatTexts.current
    val openNavigation = rememberBrowser()
    val share = rememberShare(onShareCopy)
    val haptics = rememberHaptics()
    val lat = station.latitude
    val lon = station.longitude
    val sharedPrice = station.prices[fuel]
        ?.let { stringResource(Res.string.detail_share_price, texts.fuelLabel(fuel), formatPrice(it, fuel)) }.orEmpty()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth().aboveNotices()
    ) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = Spacing.screen, vertical = Spacing.group),
            horizontalArrangement = Arrangement.spacedBy(Spacing.group)
        ) {
            Button(
                onClick = {
                    haptics.confirm()
                    if (lat != null && lon != null) openNavigation(lat, lon, name)
                },
                enabled = lat != null && lon != null,
                modifier = Modifier.weight(1f).heightIn(min = 56.dp)
            ) {
                Icon(AppIcons.Directions, contentDescription = null)
                Spacer(Modifier.width(Spacing.item))
                Text(stringResource(Res.string.detail_directions), style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(
                onClick = {
                    val mapInstance = if (lat != null && lon != null) {
                        "\nhttps://www.google.com/maps/search/?api=1&query=$lat,$lon"
                    } else {
                        ""
                    }
                    share("$name$sharedPrice\n$address, ${station.locality.titleFormat()}$mapInstance")
                },
                modifier = Modifier.size(56.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(Res.string.detail_share))
            }
            FavoriteButton(
                isFavorite = isFavorite,
                onChange = { fresh ->
                    haptics.toggle(fresh)
                    onFavorite()
                }
            )
        }
    }
}

/**
 * Favorite with morph, same pattern as FuelChip (and for the same reason without the M3 ToggleButton: its shape does
 * not bounce, the color jumps and it is announced as a checkbox). Circle → rounded square with an expressive spring;
 * color with effects; the heart crosses and grows from 0.8 to 1. Everything depends only on [isFavorite]: with
 * "Remove animations" it jumps to the final state.
 */
@Composable
private fun FavoriteButton(isFavorite: Boolean, onChange: (Boolean) -> Unit) {
    val favoriteLabel = stringResource(Res.string.detail_favorite)
    val favoriteState = stringResource(
        if (isFavorite) Res.string.detail_favorite_on else Res.string.detail_favorite_off
    )
    val expressive = remember { MotionScheme.expressive() }
    val scheme = MaterialTheme.colorScheme
    val progress by animateFloatAsState(if (isFavorite) 1f else 0f, expressive.fastSpatialSpec())
    // In dp and not in %: above 50 % the radius is clipped and the bounce would not show.
    val shape = RoundedCornerShape(lerp(BUTTON_HEIGHT / 2, 16.dp, progress).coerceAtLeast(0.dp))
    val background by animateColorAsState(
        if (isFavorite) scheme.primaryContainer else scheme.surfaceContainerHighest,
        expressive.fastEffectsSpec()
    )
    val content by animateColorAsState(
        if (isFavorite) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        expressive.fastEffectsSpec()
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(BUTTON_HEIGHT)
            .clip(shape)
            .background(background)
            // The description on the same node as the toggle: a single element for TalkBack.
            .semantics {
                contentDescription = favoriteLabel
                stateDescription = favoriteState
            }
            .toggleable(value = isFavorite, role = Role.Switch, onValueChange = onChange)
    ) {
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = {
                val grow = scaleIn(expressive.fastSpatialSpec(), initialScale = 0.8f)
                (fadeIn(expressive.fastEffectsSpec()) + grow) togetherWith fadeOut(expressive.fastEffectsSpec())
            },
            contentAlignment = Alignment.Center
        ) { marked ->
            Icon(
                if (marked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = content
            )
        }
    }
}

private val BUTTON_HEIGHT = 56.dp
