package com.cinemasub.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.components.Tag
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.formatOffset
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.start

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FileCard(
    f: SubtitleFile,
    onOpen: () -> Unit,
    onPlayVideo: () -> Unit,
    onRefreshPoster: () -> Unit,
    onEditPosterQuery: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    onLanguage: (String?) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().height(110.dp).combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val posterShape = MaterialTheme.shapes.medium.start()
            if (f.posterPath != null) {
                AsyncImage(
                    model = "${TmdbClient.IMAGE_BASE}${f.posterPath}",
                    contentDescription = f.mediaTitle ?: f.name,
                    modifier = Modifier.width(75.dp).fillMaxHeight().clip(posterShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier.width(75.dp).fillMaxHeight().clip(posterShape).background(AppTheme.DarkSurface2),
                    contentAlignment = Alignment.Center,
                ) { Text(Languages.flag(f.language), fontSize = 28.sp) }
            }
            Column(
                Modifier.weight(1f).padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        f.mediaTitle ?: f.name,
                        style = CinemaType.cardTitle,
                        color = AppTheme.TextPrimary,
                        maxLines = if (f.episodeTitle != null) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    f.episodeTitle?.let {
                        Text(it, style = CinemaType.caption, color = AppTheme.AccentBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    f.releaseYear?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = AppTheme.TextSecondary)
                        Text("\u00B7", color = AppTheme.TextTertiary, style = CinemaType.captionSmall)
                    }
                    f.mediaType?.let {
                        Tag(if (it == "tv") "SERIE" else "FILM")
                    }
                    Text(Languages.flag(f.language), style = CinemaType.caption)
                }
                val progress = if (f.lastPositionMs > 0) "Zuletzt bei ${formatClock(f.lastPositionMs)}" else "Noch nicht gestartet"
                val sync = if (f.offsetMs != 0L) " · Sync ${formatOffset(f.offsetMs)}" else ""
                Text(
                    progress + sync,
                    style = MaterialTheme.typography.labelSmall, color = AppTheme.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FileMenu(
            expanded = menu, onDismiss = { menu = false },
            onPlayVideo = onPlayVideo, onRefreshPoster = onRefreshPoster, onEditPosterQuery = onEditPosterQuery,
            onLanguage = onLanguage, onReset = onReset, onDelete = onDelete,
        )
    }
}

/** Große Kachel für den zuletzt gelesenen Titel: ein Tipp, und es geht an der gemerkten Stelle weiter. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ResumeCard(
    f: SubtitleFile, onOpen: () -> Unit,
    onPlayVideo: () -> Unit, onRefreshPoster: () -> Unit, onEditPosterQuery: () -> Unit,
    onLanguage: (String?) -> Unit, onReset: () -> Unit, onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface2),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppTheme.Hairline),
        modifier = Modifier.fillMaxWidth().height(110.dp).combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val posterShape = MaterialTheme.shapes.medium.start()
            if (f.posterPath != null) {
                AsyncImage(
                    model = "${TmdbClient.IMAGE_BASE}${f.posterPath}", contentDescription = f.mediaTitle ?: f.name,
                    modifier = Modifier.width(75.dp).fillMaxHeight().clip(posterShape), contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.width(75.dp).fillMaxHeight().clip(posterShape).background(AppTheme.DarkSurface), contentAlignment = Alignment.Center) {
                    Text(Languages.flag(f.language), fontSize = 28.sp)
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("WEITERLESEN", style = CinemaType.monoOverline, color = AppTheme.Accent)
                Text(
                    f.mediaTitle ?: f.name, style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.TextPrimary, maxLines = if (f.episodeTitle != null) 1 else 2, overflow = TextOverflow.Ellipsis,
                )
                f.episodeTitle?.let {
                    Text(it, style = CinemaType.caption, color = AppTheme.AccentBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("Bei ${formatClock(f.lastPositionMs)}", style = MaterialTheme.typography.labelMedium, color = AppTheme.TextSecondary)
            }
            Box(
                Modifier.padding(end = 14.dp).size(46.dp).clip(CircleShape).background(AppTheme.Accent),
                contentAlignment = Alignment.Center,
            ) { Text("▶", color = AppTheme.DarkBg, fontSize = 20.sp) }
        }
        FileMenu(
            expanded = menu, onDismiss = { menu = false },
            onPlayVideo = onPlayVideo, onRefreshPoster = onRefreshPoster, onEditPosterQuery = onEditPosterQuery,
            onLanguage = onLanguage, onReset = onReset, onDelete = onDelete,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EpisodeCard(
    f: SubtitleFile,
    onOpen: () -> Unit, onPlayVideo: () -> Unit, onRefreshPoster: () -> Unit, onEditPosterQuery: () -> Unit,
    onReset: () -> Unit, onDelete: () -> Unit, onLanguage: (String?) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 18.dp)) {
        Box(Modifier.width(2.dp).height(64.dp).background(AppTheme.Hairline))
        Card(
            shape = MaterialTheme.shapes.small,
            colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface2),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp).height(64.dp).combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    SeriesGrouping.episodeOf(f)?.label ?: "–", style = CinemaType.monoBody, fontWeight = FontWeight.Bold,
                    color = AppTheme.Accent,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        f.episodeTitle ?: f.name.substringBeforeLast('.'),
                        style = CinemaType.bodyCompact, fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    val progress = if (f.lastPositionMs > 0) "Zuletzt bei ${formatClock(f.lastPositionMs)}" else "Noch nicht gestartet"
                    val sync = if (f.offsetMs != 0L) " · Sync ${formatOffset(f.offsetMs)}" else ""
                    Text(progress + sync, style = MaterialTheme.typography.labelSmall, color = AppTheme.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(Languages.flag(f.language), style = CinemaType.bodyCompact)
            }
            FileMenu(
                expanded = menu, onDismiss = { menu = false },
                onPlayVideo = onPlayVideo, onRefreshPoster = onRefreshPoster, onEditPosterQuery = onEditPosterQuery,
                onLanguage = onLanguage, onReset = onReset, onDelete = onDelete,
            )
        }
    }
}
