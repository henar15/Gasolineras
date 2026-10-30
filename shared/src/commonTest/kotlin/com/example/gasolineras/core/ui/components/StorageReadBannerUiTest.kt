package com.example.gasolineras.core.ui.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.gasolineras.core.error.AppError
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.error_storage_read
import com.example.gasolineras.resources.storage_read_retry
import com.example.gasolineras.testing.setAppContent
import com.example.gasolineras.testing.waitForTexts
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
            setAppContent { StorageReadBanner(error = AppError.StorageReadFailure(), onRetry = { retries++ }) }
            val message = getString(Res.string.error_storage_read)
            val retry = getString(Res.string.storage_read_retry)
            waitForTexts(message, retry)

            // WHEN
            onNodeWithText(retry).performClick()

            // THEN
            onNodeWithText(message).assertIsDisplayed()
            assertEquals(1, retries)
        }
}
