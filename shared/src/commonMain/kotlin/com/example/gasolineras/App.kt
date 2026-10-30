package com.example.gasolineras

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.domain.SortOrder
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.navigation.AppNavigation
import com.example.gasolineras.core.navigation.twoPanes
import com.example.gasolineras.core.platform.rememberAdsPrivacy
import com.example.gasolineras.core.theme.GasolinerasTheme
import com.example.gasolineras.core.ui.StorageBannerEvent
import com.example.gasolineras.core.ui.StorageBannerViewModel
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.LocalNoticeInsets
import com.example.gasolineras.core.ui.components.NoticeInsets
import com.example.gasolineras.core.ui.components.rememberFormatTexts
import com.example.gasolineras.core.ui.components.StorageReadBanner
import com.example.gasolineras.core.utils.privacyPolicyLink
import com.example.gasolineras.features.explore.ui.ExploreEvent
import com.example.gasolineras.features.explore.ui.ExploreUiState
import com.example.gasolineras.features.explore.ui.ExploreViewModel
import com.example.gasolineras.features.settings.ui.SettingsSheet
import com.example.gasolineras.features.settings.ui.SettingsViewModel
import kotlin.time.Clock
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private val BANNER_MARGIN = 16.dp

/**
 * The app root. Provides the injected clock to every composable below.
 *
 * @param cheapestRequest each increment (the "Cheapest" shortcut) sorts the list by price.
 * @param favoritesRequest each increment (price-drop notification) opens the favorites.
 * @param onResults called every time the computed list changes (Android: updates the widget).
 */
@Composable
fun App(
    cheapestRequest: Int = 0,
    favoritesRequest: Int = 0,
    onResults: (ExploreUiState) -> Unit = {}
) {
    CompositionLocalProvider(
        LocalClock provides koinInject<Clock>(),
        LocalFormatTexts provides rememberFormatTexts()
    ) {
        AppContent(cheapestRequest, favoritesRequest, onResults)
    }
}

@Composable
private fun AppContent(cheapestRequest: Int, favoritesRequest: Int, onResults: (ExploreUiState) -> Unit) {
    val settingsViewModel = koinViewModel<SettingsViewModel>()
    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    GasolinerasTheme(mode = settings.themeMode, highContrast = settings.highContrast) {
        // A single ViewModel shared by list and detail (same data, filters and location).
        val viewModel = koinViewModel<ExploreViewModel>()
        ExploreSession(viewModel, cheapestRequest, onResults)

        // Root Surface: sets onSurface as the content color (without it, loose text comes out black in dark mode).
        Surface(color = MaterialTheme.colorScheme.surface) {
            val noticeInsets = remember { NoticeInsets() }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalNoticeInsets provides noticeInsets) {
                    // The list and the detail side by side from 720 dp (600 in landscape): tablet, foldable, landscape.
                    AppNavigation(
                        twoPanes = twoPanes(maxWidth.value, maxHeight.value),
                        windowWidth = maxWidth,
                        favoritesRequest = favoritesRequest,
                        onOpenSettings = { showSettings = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Floats over the content (never pushes it, so twoPanes and the screens' own insets stay as they are);
                // it publishes its height so what sits at the foot of the screen rises over it.
                StorageBannerOverlay(noticeInsets)
            }
        }

        if (showSettings) {
            val uriHandler = LocalUriHandler.current
            val policy = privacyPolicyLink()
            SettingsSheet(
                viewModel = settingsViewModel,
                onClose = { showSettings = false },
                onAdsPrivacy = rememberAdsPrivacy(),
                onPrivacyPolicy = policy?.let { url -> { uriHandler.openUri(url) } }
            )
        }
    }
}

/**
 * Floating card at the bottom centre while the user's saved data cannot be read. It slides and fades in and out with
 * the theme's motion scheme; on the way out the text does not vanish mid-animation because the banner falls back to the
 * only possible error.
 */
@Composable
private fun BoxScope.StorageBannerOverlay(noticeInsets: NoticeInsets) {
    val viewModel = koinViewModel<StorageBannerViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val error = state.error
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val shown = error != null
    // Published from the measure callback (nothing recomposes on a size change). Once the banner leaves nothing
    // measures it any more, so the height is cleared here.
    SideEffect { if (!shown) noticeInsets.bannerHeight = 0.dp }
    AnimatedVisibility(
        visible = shown,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            // Banner plus its margins: what the foot of the screen has to leave free.
            .onSizeChanged { if (shown) noticeInsets.bannerHeight = with(density) { it.height.toDp() } }
            .padding(BANNER_MARGIN),
        enter = slideInVertically(motion.fastSpatialSpec()) { it } + fadeIn(motion.fastEffectsSpec()),
        exit = slideOutVertically(motion.fastSpatialSpec()) { it } + fadeOut(motion.fastEffectsSpec())
    ) {
        // The exit frame falls back to the read failure so the card never loses its text while it slides out.
        StorageReadBanner(
            error = error ?: AppError.StorageReadFailure(),
            onRetry = if (state.canRetry) {
                { viewModel.onEvent(StorageBannerEvent.RetryClicked) }
            } else {
                null
            }
        )
    }
}

/**
 * Starts Explore, tells it when the app leaves and returns, applies the "cheapest" shortcut and publishes the list for
 * the widget.
 */
@Composable
private fun ExploreSession(viewModel: ExploreViewModel, cheapestRequest: Int, onResults: (ExploreUiState) -> Unit) {
    // The ViewModel follows the profile, the refuels and the clock by itself: it only has to be started (before
    // cheapestRequest so the shortcut wins on start).
    LaunchedEffect(Unit) { viewModel.onEvent(ExploreEvent.ScreenOpened) }

    // Return to the profile: after PROFILE_RETURN_THRESHOLD_MS or more away, Explore goes back to the active profile.
    // Here (outside the navigation) the lifecycle is the activity's, not each destination's. The screen finds out
    // through the reset counter and closes the detail and the selection.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onEvent(ExploreEvent.AppStopped) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onEvent(ExploreEvent.AppStarted) }

    LaunchedEffect(cheapestRequest) {
        if (cheapestRequest > 0) viewModel.onEvent(ExploreEvent.SortOrderSelected(SortOrder.PRICE))
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnResults by rememberUpdatedState(onResults)
    LaunchedEffect(state.results, state.filters.fuel) {
        if (!state.loading) currentOnResults(state)
    }
}
