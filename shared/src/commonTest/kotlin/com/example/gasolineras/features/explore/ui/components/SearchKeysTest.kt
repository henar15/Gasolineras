package com.example.gasolineras.features.explore.ui.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchKeysTest {

    @Test
    fun `given Escape pressed when the search field sees it then it closes the panel`() {
        // GIVEN / WHEN
        val action = searchKeyAction(Key.Escape, KeyEventType.KeyDown)

        // THEN
        assertEquals(SearchKeyAction.CLOSE, action)
    }

    @Test
    fun `given Escape released when the search field sees it then it is swallowed without acting again`() {
        // GIVEN / WHEN
        val action = searchKeyAction(Key.Escape, KeyEventType.KeyUp)

        // THEN
        assertEquals(SearchKeyAction.CONSUME, action)
    }

    @Test
    fun `given any other key when the search field sees it then it passes through`() {
        // GIVEN / WHEN
        val actions = listOf(
            searchKeyAction(Key.A, KeyEventType.KeyDown),
            searchKeyAction(Key.Enter, KeyEventType.KeyUp)
        )

        // THEN
        assertEquals(listOf(SearchKeyAction.PASS, SearchKeyAction.PASS), actions)
    }
}
