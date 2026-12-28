package com.example.gasolineras.features.explore.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.theme.AppIcons
import com.example.gasolineras.core.theme.ExpressiveMotion
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.ExpressiveFabMenu
import com.example.gasolineras.core.theme.components.MenuScrim
import com.example.gasolineras.core.theme.components.SheetAnchor
import com.example.gasolineras.core.theme.floatingGlass
import com.example.gasolineras.core.ui.components.aboveNotices
import com.example.gasolineras.features.explore.ui.components.loadIconCrossfade
import com.example.gasolineras.features.explore.ui.components.rememberLoadVisible
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.location_center
import com.example.gasolineras.resources.location_search_near_me
import com.example.gasolineras.resources.location_searching_description
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/** Scrim, location button, tools menu and snackbar: above the sheet and following its top edge. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BoxScope.ExploreControls(
    screen: ExploreScreenState,
    sheetState: AnchoredDraggableState<SheetAnchor>,
    actions: ExploreActions,
    navigation: ExploreNavigation,
    layout: ExploreLayout,
    requestingLocation: Boolean,
    followSheet: Boolean,
    showRecenter: Boolean,
    showTools: Boolean
) {
    val density = LocalDensity.current
    val motion = MaterialTheme.motionScheme
    MenuScrim(visible = screen.fabMenuExpanded, onClose = { screen.fabMenuExpanded = false })

    // Menu ceiling: the status bar (not the header, which with the menu open is under the scrim).
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val menuCeilingPx = with(density) { (statusBarTop + 8.dp).toPx() }
    val insetNavPx = with(density) { layout.navInset.roundToPx() }
    // Last measured height of the controls block (does not go back to 0 when hidden); only read in layout, from the
    // snackbar.
    var controlsHeightPx by remember { mutableIntStateOf(0) }
    // Above HALF the controls hide (like the location button in Google Maps).
    // Without a sheet (no map) they are always there.
    val controlsVisible by remember(followSheet, sheetState) {
        derivedStateOf {
            val a = sheetState.anchors
            !followSheet ||
                (a.size > 0 && !sheetState.offset.isNaN() && sheetState.offset >= a.positionOf(SheetAnchor.HALF) - 1f)
        }
    }
    AnimatedVisibility(
        visible = controlsVisible || screen.fabMenuExpanded,
        enter = motion.popIn(),
        exit = fadeOut(motion.fastEffectsSpec()),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            // Read in the layout phase: following the sheet does not recompose on every frame.
            .offset {
                val y = sheetState.offset
                if (y.isNaN()) IntOffset.Zero else IntOffset(0, (y - layout.totalHeightPx).roundToInt())
            }
            // The internal scroll of the menu only activates if it exceeds maxHeight: it is limited to the gap between
            // the status bar and the sheet edge. At HALF the 5 items fit; on very short screens the menu scrolls
            // instead of moving the sheet.
            .layout { measurable, c ->
                val y = sheetState.offset
                val disp = if (y.isNaN()) c.maxHeight else (y - menuCeilingPx).roundToInt().coerceIn(0, c.maxHeight)
                val p = measurable.measure(c.copy(minHeight = minOf(c.minHeight, disp), maxHeight = disp))
                layout(p.width, p.height) { p.place(0, 0) }
            }
            // No own padding: FloatingActionButtonMenu already leaves 16 dp on the right and under the FAB.
            .onSizeChanged { controlsHeightPx = it.height }
    ) {
        ControlsColumn(
            screen = screen,
            actions = actions,
            navigation = navigation,
            requestingLocation = requestingLocation,
            followSheet = followSheet,
            showRecenter = showRecenter,
            showTools = showTools
        )
    }

    // Follows the sheet edge above the controls; with them hidden (sheet above HALF) it drops to the foot of the screen,
    // over the list, instead of sticking to the header. Visibility is checked here because, hidden, the AnimatedVisibility
    // stops measuring and controlsHeightPx keeps the last height (does not go back to 0). Read in layout: no
    // recomposition.
    SnackbarHost(
        hostState = actions.snackbar,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset {
                val y = sheetState.offset
                val visibleOnes = controlsVisible || screen.fabMenuExpanded
                if (y.isNaN() || !visibleOnes || controlsHeightPx == 0) {
                    IntOffset(0, -insetNavPx)
                } else {
                    IntOffset(0, (y - layout.totalHeightPx).roundToInt() - controlsHeightPx)
                }
            }
            .padding(bottom = Spacing.item)
            .aboveNotices()
    )
}

/** Location button and tools menu stacked above the sheet edge. */
@Composable
private fun ControlsColumn(
    screen: ExploreScreenState,
    actions: ExploreActions,
    navigation: ExploreNavigation,
    requestingLocation: Boolean,
    followSheet: Boolean,
    showRecenter: Boolean,
    showTools: Boolean
) {
    val motion = MaterialTheme.motionScheme
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        AnimatedVisibility(
            visible = !screen.fabMenuExpanded && showRecenter,
            enter = motion.popIn(),
            exit = fadeOut(motion.fastEffectsSpec())
        ) {
            RecenterButton(loading = requestingLocation, withMap = followSheet, onClick = actions::recenter)
        }
        // With the detail in the sheet or the single panel the FAB would cover its action bar (A-01). It leaves with
        // scale and alpha; the menu, if open, keeps it (the detail cannot open under the scrim).
        AnimatedVisibility(
            visible = showTools || screen.fabMenuExpanded,
            enter = motion.popIn(),
            exit = fadeOut(motion.fastEffectsSpec()) +
                scaleOut(targetScale = 0.92f, animationSpec = motion.fastSpatialSpec())
        ) {
            ToolsMenu(screen, navigation)
        }
    }
}

/** The location button: the icon becomes the indicator while the position is requested. */
@Composable
private fun RecenterButton(loading: Boolean, withMap: Boolean, onClick: () -> Unit) {
    val loadingLocation by rememberLoadVisible(loading)
    SmallFloatingActionButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        // Same margin the menu applies to the FAB, so they stay aligned.
        modifier = Modifier.padding(end = Spacing.screen).floatingGlass(MaterialTheme.shapes.medium)
    ) {
        // Same button: the icon transforms into the indicator while the location is requested and goes back along the
        // inverse path.
        val expressive = ExpressiveMotion
        val searchingLocation = stringResource(Res.string.location_searching_description)
        AnimatedContent(
            targetState = loadingLocation,
            transitionSpec = { loadIconCrossfade(expressive) },
            contentAlignment = Alignment.Center
        ) { isLoading ->
            if (isLoading) {
                LoadingIndicator(Modifier.size(24.dp).semantics { contentDescription = searchingLocation })
            } else {
                // Without a map it does not center anything: it goes back to searching near the user.
                val description = if (withMap) Res.string.location_center else Res.string.location_search_near_me
                Icon(AppIcons.MyLocation, contentDescription = stringResource(description))
            }
        }
    }
}

@Composable
private fun ToolsMenu(screen: ExploreScreenState, navigation: ExploreNavigation) {
    // Each action closes the menu before navigating.
    fun action(f: () -> Unit): () -> Unit = {
        screen.fabMenuExpanded = false
        f()
    }
    ExpressiveFabMenu(
        expanded = screen.fabMenuExpanded,
        onExpandedChange = { open -> screen.fabMenuExpanded = open },
        onGarage = action(navigation.onGarage),
        onRouteMode = action(navigation.onRouteMode),
        onFavorites = action(navigation.onFavorites),
        onSettings = action { navigation.onOpenSettings() }
    )
}

internal fun MotionScheme.popIn(): EnterTransition =
    fadeIn(fastEffectsSpec()) + scaleIn(initialScale = 0.92f, animationSpec = fastSpatialSpec())
