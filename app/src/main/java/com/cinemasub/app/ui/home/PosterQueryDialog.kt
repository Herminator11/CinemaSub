package com.cinemasub.app.ui.home

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R
import com.cinemasub.app.data.SubtitleFile

/** Auftrag für [PosterQueryDialog]; ohne [initialQuery] steht der zugeordnete Titel bzw. der Dateiname im Feld. */
internal data class PosterQueryRequest(val file: SubtitleFile, val initialQuery: String? = null)

/** Dialog „Film oder Serie suchen“: Suchbegriff für das Poster selbst eingeben (Feld mit Beschriftung, H-A8). */
@Composable
internal fun PosterQueryDialog(f: SubtitleFile, initialQuery: String?, onSearch: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember(f.id, initialQuery) { mutableStateOf(initialQuery ?: f.mediaTitle ?: f.name.substringBeforeLast('.')) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(stringResource(R.string.home_poster_dialog_title), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        },
        text = {
            OutlinedTextField(query, { query = it }, singleLine = true, label = { Text(stringResource(R.string.home_poster_dialog_label)) })
        },
        confirmButton = {
            TextButton(shape = MaterialTheme.shapes.small, onClick = { onSearch(query); onDismiss() }) {
                Text(stringResource(R.string.home_poster_dialog_search))
            }
        },
        dismissButton = {
            TextButton(shape = MaterialTheme.shapes.small, onClick = onDismiss) { Text(stringResource(R.string.home_cancel)) }
        },
    )
}
