package com.example.gasolineras.features.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import com.example.gasolineras.core.theme.Spacing
import com.example.gasolineras.core.theme.components.rememberFullSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gasolineras.core.theme.components.rememberHaptics
import com.example.gasolineras.core.ui.components.SwitchRow
import com.example.gasolineras.features.settings.ui.components.CreditsSection
import com.example.gasolineras.features.settings.ui.components.ThemeModeSelector
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.settings_ads_privacy
import com.example.gasolineras.resources.settings_high_contrast_description
import com.example.gasolineras.resources.settings_high_contrast_title
import com.example.gasolineras.resources.settings_privacy_policy
import com.example.gasolineras.resources.settings_title
import org.jetbrains.compose.resources.stringResource

/** The settings sheet, driven by its [viewModel]. */
@Composable
fun SettingsSheet(
    viewModel: SettingsViewModel,
    onClose: () -> Unit,
    /** null if the consent form does not require offering this option (or there are no ads). */
    onAdsPrivacy: (() -> Unit)? = null,
    /** null while the privacy policy has no public URL. */
    onPrivacyPolicy: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsSheetContent(state = state, onEvent = viewModel::onEvent, onClose = onClose,
        onAdsPrivacy = onAdsPrivacy,
        onPrivacyPolicy = onPrivacyPolicy
    )
}

@Composable
internal fun SettingsSheetContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onClose: () -> Unit,
    onAdsPrivacy: (() -> Unit)? = null,
    onPrivacyPolicy: (() -> Unit)? = null
) {
    val haptics = rememberHaptics()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberFullSheetState(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(bottom = Spacing.section),
            verticalArrangement = Arrangement.spacedBy(Spacing.section)
        ) {
            Text(
                stringResource(Res.string.settings_title),
                style = MaterialTheme.typography.titleLargeEmphasized
            )

            ThemeModeSelector(
                selected = state.themeMode,
                onSelect = {
                    haptics.selection()
                    onEvent(SettingsEvent.ThemeModeChosen(it))
                }
            )

            SwitchRow(
                title = stringResource(Res.string.settings_high_contrast_title),
                description = stringResource(Res.string.settings_high_contrast_description),
                active = state.highContrast,
                onChange = {
                    haptics.toggle(it)
                    onEvent(SettingsEvent.HighContrastChanged(it))
                }
            )

            if (onPrivacyPolicy != null) {
                OutlinedButton(onClick = onPrivacyPolicy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.settings_privacy_policy))
                }
            }

            if (onAdsPrivacy != null) {
                OutlinedButton(onClick = onAdsPrivacy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.settings_ads_privacy))
                }
            }

            CreditsSection()
        }
    }
}
