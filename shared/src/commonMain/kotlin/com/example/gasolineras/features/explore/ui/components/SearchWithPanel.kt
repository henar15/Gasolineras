package com.example.gasolineras.features.explore.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.gasolineras.core.domain.FuelType
import com.example.gasolineras.core.domain.Place
import com.example.gasolineras.core.domain.VehicleProfile
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.core.ui.components.ProfileChip
import com.example.gasolineras.features.explore.domain.Suggestions
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.filters_title
import com.example.gasolineras.resources.search_clear
import com.example.gasolineras.resources.search_field_label
import com.example.gasolineras.resources.search_hint
import com.example.gasolineras.resources.search_hint_short
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

/** Radius of the search container when it is already the suggestions panel. */
internal val PANEL_RADIUS = 24.dp

/** Profile chip in the search row: (row 60 − 36) / 2 = 12 dp above and below, equal to the start margin. */
private val PROFILE_CHIP_HEIGHT = 36.dp

/**
 * A single glass container: the search field on top and, with the panel open, the suggestions below. On opening it
 * goes from pill to card (radius interpolated in dp with an expressive spring), grows with animateContentSize and
 * turns opaque with effects; the content enters with a fade when the container has almost grown and, on closing,
 * leaves first.
 *
 * The text field always occupies the same place in the tree: moving it to another branch would take its focus away
 * and close the panel.
 */
@Composable
internal fun SearchWithPanel(
    panelOpen: Boolean,
    search: String,
    onSearchChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFocus: (Boolean) -> Unit,
    onEscape: () -> Unit,
    activeFilters: Int,
    onFilters: () -> Unit,
    onRowHeight: (Int) -> Unit,
    onContainerHeight: (Int) -> Unit,
    profile: VehicleProfile?,
    modifiedProfile: Boolean,
    onProfile: () -> Unit,
    suggestions: Suggestions,
    fuel: FuelType,
    onBrand: (String) -> Unit,
    onStation: (String) -> Unit,
    onPlace: (Place) -> Unit
) {
    val expressive = remember { MotionScheme.expressive() }
    val density = LocalDensity.current
    var rowHeight by remember { mutableStateOf(56.dp) }

    val progress by animateFloatAsState(
        if (panelOpen) 1f else 0f,
        expressive.defaultSpatialSpec()
    )
    // Pill (radius = height / 2) → card. In dp and not in %, so the bounce shows.
    val shape = RoundedCornerShape(lerp(rowHeight / 2, PANEL_RADIUS, progress).coerceAtLeast(0.dp))
    val opaque by animateFloatAsState(if (panelOpen) 1f else 0f, expressive.defaultEffectsSpec())
    val almostGrown by remember { derivedStateOf { progress > 0.7f } }
    val panelAlpha by animateFloatAsState(
        if (panelOpen && almostGrown) 1f else 0f,
        if (panelOpen) expressive.defaultEffectsSpec() else expressive.fastEffectsSpec()
    )
    // Stays composed while it fades; when removed, the container shrinks (inverse path).
    val composedPanel by remember(panelOpen) { derivedStateOf { panelOpen || panelAlpha > 0f } }

    // Glass over the map: the content inherits onSurface (Surface used to do it).
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { onContainerHeight(it.height) }
                // Before animateContentSize: the glass takes the animated size and its shadow is not clipped.
                .floatingGlass(shape, opaqueProgress = opaque)
                .animateContentSize(expressive.defaultSpatialSpec())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged {
                        rowHeight = with(density) { it.height.toDp() }
                        onRowHeight(it.height)
                    }
                    .padding(horizontal = Spacing.group, vertical = Spacing.line)
            ) {
                // Inside a row of 60 dp: 36 dp leaves 12 dp above and below, the same as the start margin.
                if (profile != null) {
                    ProfileChip(
                        profile = profile,
                        modified = modifiedProfile,
                        onClick = onProfile,
                        modifier = Modifier.heightIn(min = PROFILE_CHIP_HEIGHT)
                    )
                    Spacer(Modifier.width(Spacing.item))
                }
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(Spacing.item))
                val searchLabel = stringResource(Res.string.search_field_label)
                TextField(
                    value = search,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            // With the profile chip next to it the whole phrase does not fit.
                            stringResource(
                                if (profile != null) Res.string.search_hint_short else Res.string.search_hint
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onPreviewKeyEvent { handleSearchKey(it, onEscape) }
                        .onFocusChanged { onFocus(it.isFocused) }
                        .semantics { contentDescription = searchLabel }
                )
                if (search.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = stringResource(Res.string.search_clear))
                    }
                }
                BadgedBox(
                    badge = {
                        if (activeFilters > 0) Badge { Text("$activeFilters") }
                    }
                ) {
                    IconButton(onClick = onFilters) {
                        Icon(AppIcons.Tune, contentDescription = stringResource(Res.string.filters_title))
                    }
                }
            }
            if (composedPanel) {
                SuggestionsPanel(
                    suggestions = suggestions,
                    fuel = fuel,
                    // While it fades out on closing it can no longer be chosen again.
                    active = panelOpen,
                    onBrand = onBrand,
                    onStation = onStation,
                    onPlace = onPlace,
                    modifier = Modifier.graphicsLayer { alpha = panelAlpha }
                )
            }
        }
    }
}
