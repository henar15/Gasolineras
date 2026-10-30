package com.example.gasolineras.features.settings.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.settings_ads_privacy
import com.example.gasolineras.resources.settings_high_contrast_title
import com.example.gasolineras.resources.settings_privacy_policy
import com.example.gasolineras.resources.settings_theme_dark
import com.example.gasolineras.resources.settings_theme_light
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.waitForTexts
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class SettingsSheetUiTest {

    private val events = mutableListOf<SettingsEvent>()
    private var policyOpened = 0
    private var adsPrivacyOpened = 0

    private fun ComposeUiTest.mount(
        state: SettingsUiState = SettingsUiState(),
        withPolicy: Boolean = false,
        withAdsPrivacy: Boolean = false
    ) = setAppContent {
        SettingsSheetContent(
            state = state,
            onEvent = { events += it },
            onClose = {},
            onAdsPrivacy = if (withAdsPrivacy) ({ adsPrivacyOpened++ }) else null,
            onPrivacyPolicy = if (withPolicy) ({ policyOpened++ }) else null
        )
    }

    @Test
    fun `given the dark theme when the sheet is shown then only dark is on and light can be chosen`() =
        runComposeUiTest {
            // GIVEN
            mount(SettingsUiState(themeMode = ThemeMode.DARK))
            val dark = getString(Res.string.settings_theme_dark)
            val light = getString(Res.string.settings_theme_light)
            waitForTexts(dark, light)

            // WHEN
            onNodeWithText(light).performClick()

            // THEN
            onNodeWithText(dark).assertIsOn()
            onNodeWithText(light).assertIsOff()
            assertEquals(listOf<SettingsEvent>(SettingsEvent.ThemeModeChosen(ThemeMode.LIGHT)), events)
        }

    @Test
    fun `given high contrast is off when its row is tapped then it is reported as switched on`() = runComposeUiTest {
        // GIVEN
        mount(SettingsUiState(highContrast = false))
        val title = getString(Res.string.settings_high_contrast_title)
        waitForTexts(title)
        onNodeWithText(title).assertIsOff()

        // WHEN
        onNodeWithText(title).performClick()

        // THEN
        assertEquals(listOf<SettingsEvent>(SettingsEvent.HighContrastChanged(true)), events)
    }

    @Test
    fun `given high contrast is on when the sheet is shown then its switch is on`() = runComposeUiTest {
        // GIVEN
        mount(SettingsUiState(highContrast = true))
        val title = getString(Res.string.settings_high_contrast_title)
        waitForTexts(title)

        // WHEN / THEN
        onNodeWithText(title).assertIsOn()
    }

    @Test
    fun `given no privacy callbacks when the sheet is shown then there are no privacy buttons`() = runComposeUiTest {
        // GIVEN
        mount()
        waitForTexts(getString(Res.string.settings_high_contrast_title))

        // WHEN / THEN
        onNodeWithText(getString(Res.string.settings_privacy_policy)).assertDoesNotExist()
        onNodeWithText(getString(Res.string.settings_ads_privacy)).assertDoesNotExist()
    }

    @Test
    fun `given the privacy callbacks when their buttons are tapped then each one runs`() = runComposeUiTest {
        // GIVEN
        mount(withPolicy = true, withAdsPrivacy = true)
        val policy = getString(Res.string.settings_privacy_policy)
        val ads = getString(Res.string.settings_ads_privacy)
        waitForTexts(policy, ads)

        // WHEN
        onNodeWithText(policy).performScrollTo().performClick()
        onNodeWithText(ads).performScrollTo().performClick()

        // THEN
        assertEquals(1, policyOpened)
        assertEquals(1, adsPrivacyOpened)
    }
}
