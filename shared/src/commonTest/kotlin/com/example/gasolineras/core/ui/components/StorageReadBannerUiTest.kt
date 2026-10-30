package com.example.gasolineras.core.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import com.example.gasolineras.core.domain.ThemeMode
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.core.theme.GasolinerasTheme
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.error_storage_read
import com.example.gasolineras.resources.storage_read_retry
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class StorageReadBannerUiTest {

    @Test
    fun `given a read failure when the banner is shown then the message and the retry button appear`() =
        runComposeUiTest {
            // GIVEN
            var retries = 0
            setContent {
                GasolinerasTheme(mode = ThemeMode.LIGHT) {
                    StorageReadBanner(error = AppError.StorageReadFailure(), onRetry = { retries++ })
                }
            }
            val message = getString(Res.string.error_storage_read)
            val retry = getString(Res.string.storage_read_retry)
            // The texts load from resources on their own schedule, which Compose does not wait for.
            waitUntilExactlyOneExists(hasText(message), timeoutMillis = 5_000)
            waitUntilExactlyOneExists(hasText(retry), timeoutMillis = 5_000)

            // WHEN
            onNodeWithText(retry).performClick()

            // THEN
            onNodeWithText(message).assertIsDisplayed()
            assertEquals(1, retries)
        }
}
