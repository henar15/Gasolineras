package com.example.gasolineras.core.ui

import androidx.compose.ui.unit.dp
import com.example.gasolineras.core.ui.components.NoticeInsets
import kotlin.test.Test
import kotlin.test.assertEquals

class NoticeLayoutTest {

    @Test
    fun `without a banner nothing is lifted`() {
        val insets = NoticeInsets()
        assertEquals(8.dp, insets.lift(8.dp))
    }

    @Test
    fun `snackbar and action bar rise by the banner height`() {
        val insets = NoticeInsets()
        insets.bannerHeight = 56.dp
        assertEquals(64.dp, insets.lift(8.dp))
        assertEquals(56.dp, insets.lift(0.dp))
    }

    @Test
    fun `when the banner leaves everything goes back down`() {
        val insets = NoticeInsets()
        insets.bannerHeight = 56.dp
        insets.bannerHeight = 0.dp
        assertEquals(8.dp, insets.lift(8.dp))
    }
}
