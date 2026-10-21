package com.example.gasolineras.features.garage.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.gasolineras.resources.Res
import com.example.gasolineras.resources.action_cancel
import com.example.gasolineras.resources.editor_delete_confirm
import com.example.gasolineras.resources.editor_delete_text
import com.example.gasolineras.resources.editor_delete_title
import com.example.gasolineras.resources.editor_discard_confirm
import com.example.gasolineras.resources.editor_discard_keep
import com.example.gasolineras.resources.editor_discard_text
import com.example.gasolineras.resources.editor_discard_title
import org.jetbrains.compose.resources.stringResource

/** Leaving with unsaved changes. */
@Composable
fun DiscardChangesDialog(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(Res.string.editor_discard_title)) },
        text = { Text(stringResource(Res.string.editor_discard_text)) },
        confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(Res.string.editor_discard_confirm)) } },
        dismissButton = { TextButton(onClick = onKeepEditing) { Text(stringResource(Res.string.editor_discard_keep)) } }
    )
}

@Composable
fun DeleteProfileDialog(profileName: String, onDelete: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.editor_delete_title, profileName)) },
        text = { Text(stringResource(Res.string.editor_delete_text)) },
        confirmButton = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(stringResource(Res.string.editor_delete_confirm)) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) } }
    )
}
