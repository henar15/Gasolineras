package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.ui.components.FuelRow
import com.example.gasolineras.core.ui.components.ProfileChangesBar
import com.example.gasolineras.features.explore.ui.components.SearchAreaPill
import com.example.gasolineras.features.explore.ui.components.SearchWithPanel
import com.example.gasolineras.features.explore.ui.components.blockTouches

/**
 * The floating controls on top: the search field (which becomes the suggestions panel) and the fuel selector. While a
 * detail fills the sheet it is not [shown] (A-16): it slides up and fades; with "reduce motion" it only fades.
 */
@Composable
internal fun BoxScope.ExploreHeader(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    panelOpen: Boolean,
    shown: Boolean
) {
    val density = LocalDensity.current
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter).then(headerStepAside(shown))
            // Open or closing, above the sheet; otherwise the menu scrim must cover it.
            .zIndex(if (panelOpen || screen.grownContainer) 1f else 0f)
            .statusBarsPadding()
            .padding(horizontal = Spacing.screen, vertical = Spacing.item)
    ) {
        Box {
            // Closed-state layer: gap for the search field and chips. Only the search row and the chips are measured,
            // which do not change when the panel opens: the container grows above without moving the map or the sheet
            // anchors.
            Column {
                Spacer(Modifier.height(screen.searchHeight + 8.dp))
                val chipsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                val chipsAlpha by animateFloatAsState(if (panelOpen) 0f else 1f, chipsSpec)
                Box(
                    Modifier
                        .onSizeChanged { if (!panelOpen) screen.chipsHeight = with(density) { it.height.toDp() } }
                        .graphicsLayer { alpha = chipsAlpha }
                        // Hidden under the panel: neither touches nor TalkBack.
                        .then(if (panelOpen) Modifier.clearAndSetSemantics {}.blockTouches() else Modifier)
                ) {
                    FuelRow(
                        selectedItem = state.filters.fuel,
                        onChange = {
                            actions.haptics.selection()
                            actions.onEvent(ExploreEvent.FuelSelected(it))
                        }
                    )
                }
            }

            // Opening the panel carries no haptic: the keyboard causes it.
            SearchWithPanel(
                panelOpen = panelOpen,
                search = state.search,
                onSearchChange = { actions.onEvent(ExploreEvent.SearchChanged(it)) },
                onSearch = actions::searchWithKeyboard,
                onFocus = { screen.focusedSearch = it },
                onEscape = actions::clearFocus,
                activeFilters = state.activeFilters,
                onFilters = { screen.showFilters = true },
                onRowHeight = { px ->
                    screen.searchRowHeightPx = px
                    if (!panelOpen) screen.searchHeight = with(density) { px.toDp() }
                },
                onContainerHeight = { screen.containerHeightPx = it },
                profile = state.profiles?.active,
                modifiedProfile = state.profiles != null && state.profileModified,
                onProfile = { screen.showProfileSelector = true },
                suggestions = state.suggestions,
                fuel = state.filters.fuel,
                onBrand = { brand ->
                    actions.pickSuggestion { actions.onEvent(ExploreEvent.BrandSuggestionPicked(brand)) }
                },
                onStation = { id -> actions.pickSuggestion { actions.openDetail(id) } },
                onPlace = actions::pickPlace
            )
        }

        // With the panel open it would fall under it, above the sheet. During "Search this area" the load is already
        // seen in the pill.
        AnimatedVisibility(visible = state.updating && !panelOpen && !screen.searchingArea) {
            LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(top = Spacing.tight))
        }
    }
}

/**
 * The space the overlays under the header take: the update indicator pushes them down ([pillMargin]) and the
 * "Unsaved changes" bar pushes the pill down ([barGap]). The animated values are read lazily (in layout), so a frame
 * of the animation does not recompose the screen.
 */
@Stable
internal class OverlayGaps(
    private val pillMarginState: State<Dp>,
    private val barGapState: State<Dp>,
    val barVisible: Boolean,
    private val barHeightState: MutableState<Dp>
) {
    val pillMargin: Dp get() = pillMarginState.value
    val barGap: Dp get() = barGapState.value
    var barHeight: Dp
        get() = barHeightState.value
        set(value) {
            barHeightState.value = value
        }
}

@Composable
internal fun rememberOverlayGaps(
    state: ExploreUiState,
    screen: ExploreScreenState,
    panelOpen: Boolean
): OverlayGaps {
    val motion = MaterialTheme.motionScheme
    val pillMargin = animateDpAsState(
        if (state.updating && !screen.searchingArea && !panelOpen) 8.dp else 0.dp,
        motion.fastSpatialSpec()
    )
    val barVisible = state.profiles != null && state.profileModified && !panelOpen
    val barHeight = remember { mutableStateOf(48.dp) }
    val barGap = animateDpAsState(if (barVisible) barHeight.value + 8.dp else 0.dp, motion.fastSpatialSpec())
    return remember(barVisible, pillMargin, barGap, barHeight) {
        OverlayGaps(pillMargin, barGap, barVisible, barHeight)
    }
}

/**
 * "Unsaved changes" bar and "Search this area" pill: overlays outside the measured header so as not to alter its height.
 * If they coincide, the bar goes on top and the pill drops by its height plus 8 dp.
 */
@Composable
internal fun BoxScope.ExploreOverlays(
    state: ExploreUiState,
    screen: ExploreScreenState,
    actions: ExploreActions,
    layout: ExploreLayout,
    panelOpen: Boolean,
    areaLoadVisible: Boolean,
    gaps: OverlayGaps
) {
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val profiles = state.profiles
    if (profiles != null) {
        val others = remember(profiles.items, profiles.activeId) {
            profiles.items.filter { it.id != profiles.activeId }
        }
        ProfileChangesBar(
            visible = gaps.barVisible,
            active = profiles.active,
            others = others,
            // The active profile does not change: it is enough to apply it again (without writing to disk).
            onRestore = { actions.onEvent(ExploreEvent.ProfileRestored) },
            onRefresh = { id -> actions.onEvent(ExploreEvent.SavedToProfile(id)) },
            onSaveAsNew = { name, type -> actions.onEvent(ExploreEvent.SavedAsNewProfile(name, type)) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = layout.headerBorder + 8.dp)
                .offset { IntOffset(0, gaps.pillMargin.roundToPx()) }
                // Hidden it only measures the accessibility notice (1 dp): it does not count as the bar height.
                .onSizeChanged {
                    if (gaps.barVisible && it.height > 0) gaps.barHeight = with(density) { it.height.toDp() }
                }
        )
    }
    AnimatedVisibility(
        visible = (screen.pendingArea != null || screen.searchingArea) && !panelOpen,
        enter = motion.popIn(),
        exit = fadeOut(motion.fastEffectsSpec()),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = layout.headerBorder + 8.dp)
            // Read in layout: the animated gap does not recompose the screen.
            .offset { IntOffset(0, (gaps.pillMargin + gaps.barGap).roundToPx()) }
    ) {
        SearchAreaPill(
            // Without a pending area the pill can only be leaving: it goes compact, without unfolding the text again
            // while it fades.
            compact = screen.searchingArea || screen.pendingArea == null,
            loading = areaLoadVisible,
            onClick = actions::searchPendingArea
        )
    }
}
