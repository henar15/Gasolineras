package com.example.gasolineras.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.route_clear_description
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.stringResource

/**
 * A place text field. It uses a TextFieldState so the label can stay always on top (alwaysMinimize): that way the
 * help text («Tu ubicación») shows without focus. The ViewModel still rules: if the text changes from outside
 * (choosing a suggestion, clearing) it is copied here; what is typed is sent to it. The sent values with no echo yet:
 * when coming back from the ViewModel they must not overwrite what was typed later (with fast typing the echo of
 * "Tol" arrives when the field already says "Tole").
 */
@Composable
fun PlaceField(
    label: String,
    text: String,
    empty: String,
    onText: (String) -> Unit,
    onFocus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    emptyIcon: ImageVector? = null
) {
    val state = rememberTextFieldState(text)
    val sent = remember { ArrayDeque<String>() }
    // What the ViewModel put (or the initial value): it is not sent back as if it had been typed.
    val outerRing = remember { arrayOf<String?>(text) }
    val onType by rememberUpdatedState(onText)
    LaunchedEffect(text) {
        val echo = sent.indexOf(text)
        if (echo >= 0) {
            repeat(echo + 1) { sent.removeFirst() }
        } else if (state.text.toString() != text) {
            sent.clear()
            outerRing[0] = text
            state.setTextAndPlaceCursorAtEnd(text)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect {
            if (it == outerRing[0]) {
                outerRing[0] = null
            } else {
                outerRing[0] = null
                sent.addLast(it)
                onType(it)
            }
        }
    }
    OutlinedTextField(
        state = state,
        label = { Text(label) },
        labelPosition = TextFieldLabelPosition.Cutout(isAlwaysMinimized = true),
        placeholder = { Text(empty, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = if (emptyIcon != null && text.isEmpty()) {
            { Icon(emptyIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        trailingIcon = {
            if (text.isNotEmpty()) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Clear,
                        contentDescription = stringResource(Res.string.route_clear_description, label)
                    )
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFocus() }
            // The web exposes the field with no name: the label is not passed on to the accessibility tree.
            .semantics { contentDescription = label }
    )
}
