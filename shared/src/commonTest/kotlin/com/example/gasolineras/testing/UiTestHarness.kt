package com.example.gasolineras.testing

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.test.waitUntilExactlyOneExists
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.platform.AdsController
import com.example.gasolineras.core.platform.DisabledAdsController
import com.example.gasolineras.core.theme.GasolinerasTheme
import com.example.gasolineras.core.ui.components.LocalClock
import com.example.gasolineras.core.ui.components.LocalFormatTexts
import com.example.gasolineras.core.ui.components.rememberFormatTexts
import org.koin.core.Koin
import org.koin.core.KoinApplication
import org.koin.mp.KoinPlatformTools

/** How long a test waits for something that loads on its own schedule (texts from resources). */
private const val LOAD_TIMEOUT_MS = 15_000L

/**
 * Mounts [content] the way the app does, minus the navigation: the real texts of the language (not the test fixture),
 * a clock the test controls and the light theme. Screens that show ads or read them from Koin use [setAppContentWithKoin].
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.setAppContent(clock: FakeClock = FakeClock(), content: @Composable () -> Unit) {
    setContent {
        CompositionLocalProvider(LocalFormatTexts provides rememberFormatTexts(), LocalClock provides clock) {
            GasolinerasTheme(mode = ThemeMode.LIGHT) { Surface { content() } }
        }
    }
}

/**
 * A Koin with only the ads switched off, registered once as the default one (what `koinInject` reads). It is built by
 * hand, declaring the instance, and not with `startKoin { }`, `koinConfiguration`, `KoinApplication` or a `module { }`:
 * the Koin compiler treats those as entry points and checks the whole app graph, which has no platform bindings here.
 */
private val adsOffKoin: Koin by lazy {
    val app = KoinApplication.init()
    app.koin.declare<AdsController>(DisabledAdsController)
    KoinPlatformTools.defaultContext().startKoin(app)
    app.koin
}

/** [setAppContent] with a Koin that has the ads switched off (`DisabledAdsController`, never ready). */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.setAppContentWithKoin(clock: FakeClock = FakeClock(), content: @Composable () -> Unit) {
    adsOffKoin
    setAppContent(clock, content)
}

/**
 * Waits until each of [texts] is on screen. The texts come from resources that load on their own schedule, which
 * Compose does not count as busy: without this a test can look for a text before it exists.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForTexts(vararg texts: String) {
    texts.forEach { waitUntilExactlyOneExists(hasText(it), timeoutMillis = LOAD_TIMEOUT_MS) }
}

/** Like [waitForTexts] for icons and buttons that are named by their content description. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForDescriptions(vararg descriptions: String) {
    descriptions.forEach { waitUntilAtLeastOneExists(hasContentDescription(it), timeoutMillis = LOAD_TIMEOUT_MS) }
}
