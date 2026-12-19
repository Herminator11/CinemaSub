package com.cinemasub.app.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.Languages
import com.cinemasub.app.ui.AppTheme

/** Kontextmenü (langer Druck) – gemeinsam für normale Karten und die „Weiterlesen“-Kachel. */
@Composable
internal fun FileMenu(
    expanded: Boolean, onDismiss: () -> Unit,
    onPlayVideo: () -> Unit, onRefreshPoster: () -> Unit, onEditPosterQuery: () -> Unit,
    onLanguage: (String?) -> Unit, onReset: () -> Unit, onDelete: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = AppTheme.DarkSurface2) {
        DropdownMenuItem(text = { Text("Mit Video abspielen") }, onClick = { onPlayVideo(); onDismiss() })
        DropdownMenuItem(text = { Text("Poster neu suchen") }, onClick = { onRefreshPoster(); onDismiss() })
        DropdownMenuItem(text = { Text("Titel manuell suchen…") }, onClick = { onEditPosterQuery(); onDismiss() })
        HorizontalDivider(color = AppTheme.Hairline)
        Languages.all.forEach { (code, label) ->
            DropdownMenuItem(text = { Text("${Languages.flag(code)}  $label") }, onClick = { onLanguage(code); onDismiss() })
        }
        HorizontalDivider(color = AppTheme.Hairline)
        DropdownMenuItem(text = { Text("Zurücksetzen (Position, Sync, Tempo)") }, onClick = { onReset(); onDismiss() })
        DropdownMenuItem(text = { Text("Aus Liste entfernen") }, onClick = { onDelete(); onDismiss() })
    }
}
