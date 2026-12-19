package com.cinemasub.app.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R

/** Rückfrage vor dem Wiederherstellen: überschreibt vorhandene Titel und Einstellungen. */
@Composable
internal fun RestoreConfirmDialog(onPick: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.settings_restore_title), style = MaterialTheme.typography.headlineSmall) },
        text = { Text(stringResource(R.string.settings_restore_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = onPick) { Text(stringResource(R.string.settings_restore_pick)) } },
        dismissButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}

/** Ergebnis von Sichern, Wiederherstellen oder Aufräumen. */
@Composable
internal fun NoticeDialog(notice: Notice, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(notice.title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                stringResource(notice.text, *notice.args.toTypedArray()),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = onDismiss) { Text(stringResource(R.string.settings_ok)) } },
    )
}
