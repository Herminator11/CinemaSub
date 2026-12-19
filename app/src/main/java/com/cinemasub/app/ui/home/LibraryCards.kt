package com.cinemasub.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.components.LanguageBadge
import com.cinemasub.app.ui.components.Tag
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.formatOffset
import com.cinemasub.app.ui.theme.CinemaType

/** Karte eines Einzeltitels. */
@Composable
internal fun FileCard(f: SubtitleFile, onOpen: () -> Unit, actions: FileActions, modifier: Modifier = Modifier) {
    val title = f.mediaTitle ?: f.name
    MediaCard(
        posterPath = f.posterPath, placeholder = placeholderFor(f),
        onClick = onOpen, onClickLabel = stringResource(R.string.home_action_open),
        menuDescription = stringResource(R.string.home_actions_for, title),
        menuItems = { close -> FileMenuItems(f, actions, close) },
        modifier = modifier,
    ) {
        Column {
            Text(
                title, style = CinemaType.cardTitle, color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (f.episodeTitle != null) 1 else 2, overflow = TextOverflow.Ellipsis,
            )
            f.episodeTitle?.let {
                Text(it, style = CinemaType.caption, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            f.releaseYear?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MetaDot()
            }
            f.mediaType?.let {
                Tag(stringResource(if (it == "tv") R.string.home_tag_series else R.string.home_tag_movie))
            }
            if (f.language != null) LanguageBadge(f.language)
        }
        ProgressLine(f)
    }
}

/** Große Kachel für den zuletzt gelesenen Titel: ein Tipp, und es geht an der gemerkten Stelle weiter. */
@Composable
internal fun ResumeCard(f: SubtitleFile, onOpen: () -> Unit, actions: FileActions, modifier: Modifier = Modifier) {
    val title = f.mediaTitle ?: f.name
    MediaCard(
        posterPath = f.posterPath, placeholder = placeholderFor(f),
        onClick = onOpen, onClickLabel = stringResource(R.string.home_action_resume),
        menuDescription = stringResource(R.string.home_actions_for, title),
        menuItems = { close -> FileMenuItems(f, actions, close) },
        modifier = modifier,
        emphasized = true,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        trailing = {
            // Nur Hinweis auf die Aktion der Karte (dekorativ); Cyan bleibt dem Haupt-FAB vorbehalten (H-N4).
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(46.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        },
    ) {
        Text(stringResource(R.string.home_resume_overline), style = CinemaType.monoOverline, color = MaterialTheme.colorScheme.primary)
        Text(
            title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (f.episodeTitle != null) 1 else 2, overflow = TextOverflow.Ellipsis,
        )
        f.episodeTitle?.let {
            Text(it, style = CinemaType.caption, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            stringResource(R.string.home_resume_position, formatClock(f.lastPositionMs)),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Aufgeklappte Folge einer Serie, eingerückt unter der Serienkarte. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EpisodeCard(f: SubtitleFile, onOpen: () -> Unit, actions: FileActions, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    val title = f.episodeTitle ?: f.name.substringBeforeLast('.')
    Row(modifier.fillMaxWidth().padding(start = 18.dp).height(IntrinsicSize.Min)) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(AppTheme.Hairline))
        Card(
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .combinedClickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.home_action_open),
                        onLongClickLabel = stringResource(R.string.home_actions_show),
                        onLongClick = { menu = true },
                        onClick = onOpen,
                    )
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    SeriesGrouping.episodeOf(f)?.label ?: "–", style = CinemaType.monoBody, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Column(Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        title, style = CinemaType.bodyCompact, fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    ProgressLine(f)
                }
                if (f.language != null) LanguageBadge(f.language)
                CardMenuButton(
                    expanded = menu, onExpandedChange = { menu = it },
                    contentDescription = stringResource(R.string.home_actions_for, title),
                    items = { close -> FileMenuItems(f, actions, close) },
                )
            }
        }
    }
}

/** „Zuletzt bei 01:15:12 · Sync −0,3 s“ bzw. „Noch nicht gestartet“. */
@Composable
private fun ProgressLine(f: SubtitleFile) {
    val progress = if (f.lastPositionMs > 0) stringResource(R.string.home_progress_at, formatClock(f.lastPositionMs))
    else stringResource(R.string.home_progress_none)
    val sync = if (f.offsetMs != 0L) stringResource(R.string.home_progress_sync, formatOffset(f.offsetMs)) else ""
    Text(
        progress + sync,
        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/** Trennpunkt zwischen Metadaten; reine Optik, TalkBack überspringt ihn. */
@Composable
internal fun MetaDot() {
    Text(
        "\u00B7", color = MaterialTheme.colorScheme.outline, style = CinemaType.captionSmall,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

private fun placeholderFor(f: SubtitleFile) = when (f.mediaType) {
    "tv" -> Icons.Rounded.Tv
    "movie" -> Icons.Rounded.Movie
    else -> Icons.Rounded.Subtitles
}
