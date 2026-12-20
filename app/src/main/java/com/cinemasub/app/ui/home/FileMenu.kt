package com.cinemasub.app.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.components.LanguageBadge

/**
 * Sichtbarer Zugang zum Kontextmenü einer Karte (H-A1): `MoreVert`-Knopf, an dem das Menü hängt.
 * Langer Druck auf die Karte öffnet dasselbe Menü über [expanded].
 */
@Composable
internal fun CardMenuButton(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    contentDescription: String,
    items: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    Box {
        IconButton(onClick = { onExpandedChange(true) }) {
            Icon(Icons.Rounded.MoreVert, contentDescription, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(
            expanded = expanded, onDismissRequest = { onExpandedChange(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) { items { onExpandedChange(false) } }
    }
}

/** Menüeintrag mit Icon; schließt das Menü nach der Aktion. */
@Composable
internal fun MenuItem(text: String, icon: ImageVector?, close: () -> Unit, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null) } },
        onClick = { onClick(); close() },
    )
}

/** Inhalt des Kontextmenüs einer Datei – gemeinsam für Karte, Weiterlesen-Kachel und Folge. */
@Composable
internal fun ColumnScope.FileMenuItems(f: SubtitleFile, actions: FileActions, close: () -> Unit) {
    MenuItem(stringResource(R.string.home_menu_play_video), Icons.Rounded.OndemandVideo, close) { actions.onPlayVideo(f) }
    MenuItem(stringResource(R.string.home_menu_refresh_poster), Icons.Rounded.ImageSearch, close) { actions.onRefreshPoster(f) }
    MenuItem(stringResource(R.string.home_menu_search_title), Icons.AutoMirrored.Rounded.ManageSearch, close) { actions.onEditPosterQuery(f) }
    HorizontalDivider(color = AppTheme.Hairline)
    Languages.all.forEach { (code, label) ->
        DropdownMenuItem(
            text = { Text(label) },
            // Das Kürzel ist nur Optik; TalkBack liest den Sprachnamen aus dem Text.
            leadingIcon = { Box(Modifier.clearAndSetSemantics {}) { LanguageBadge(code) } },
            trailingIcon = if (code == f.language) ({ Icon(Icons.Rounded.Check, contentDescription = null) }) else null,
            onClick = { actions.onLanguage(f, code); close() },
            modifier = Modifier.semantics { selected = code == f.language },
        )
    }
    HorizontalDivider(color = AppTheme.Hairline)
    MenuItem(stringResource(R.string.home_menu_details), Icons.Rounded.Info, close) { actions.onDetails(f) }
    MenuItem(stringResource(R.string.home_menu_reset), Icons.Rounded.RestartAlt, close) { actions.onReset(f) }
    MenuItem(stringResource(R.string.home_menu_remove), Icons.Rounded.DeleteOutline, close) { actions.onDelete(f) }
}
