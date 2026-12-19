package com.cinemasub.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.components.Tag
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.start

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GroupCard(
    g: SeriesGroup, expanded: Boolean, onToggle: () -> Unit,
    onRefreshPoster: () -> Unit, onResetAll: () -> Unit, onDeleteAll: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().height(110.dp).combinedClickable(onClick = onToggle, onLongClick = { menu = true }),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val posterShape = MaterialTheme.shapes.medium.start()
            if (g.posterPath != null) {
                AsyncImage(
                    model = "${TmdbClient.IMAGE_BASE}${g.posterPath}", contentDescription = g.title,
                    modifier = Modifier.width(75.dp).fillMaxHeight().clip(posterShape), contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.width(75.dp).fillMaxHeight().clip(posterShape).background(AppTheme.DarkSurface2), contentAlignment = Alignment.Center) { Text("🎞", fontSize = 28.sp) }
            }
            Column(
                Modifier.weight(1f).padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    g.title, style = CinemaType.cardTitle, color = AppTheme.TextPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    g.year?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = AppTheme.TextSecondary)
                        Text("\u00B7", color = AppTheme.TextTertiary, style = CinemaType.captionSmall)
                    }
                    Tag("${g.episodes.size} FOLGEN", highlighted = true)
                    if (g.seasons.isNotEmpty()) {
                        Text(
                            if (g.seasons.size == 1) "Staffel ${g.seasons.first()}" else "Staffel ${g.seasons.first()}–${g.seasons.last()}",
                            style = MaterialTheme.typography.labelSmall, color = AppTheme.TextSecondary,
                        )
                    }
                }
                val last = g.lastUsed
                Text(
                    last?.let { "Zuletzt: ${SeriesGrouping.episodeOf(it)?.label ?: "Folge"} · ${formatClock(it.lastPositionMs)}" } ?: "Noch nicht gestartet",
                    style = MaterialTheme.typography.labelSmall, color = AppTheme.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text(if (expanded) "▾" else "▸", Modifier.padding(end = 16.dp), fontSize = 20.sp, color = AppTheme.Accent)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = AppTheme.DarkSurface2) {
            DropdownMenuItem(text = { Text(if (expanded) "Zuklappen" else "Aufklappen") }, onClick = { onToggle(); menu = false })
            DropdownMenuItem(text = { Text("Poster neu suchen") }, onClick = { onRefreshPoster(); menu = false })
            HorizontalDivider(color = AppTheme.Hairline)
            DropdownMenuItem(text = { Text("Alle Folgen zurücksetzen") }, onClick = { onResetAll(); menu = false })
            DropdownMenuItem(text = { Text("Alle Folgen entfernen") }, onClick = { onDeleteAll(); menu = false })
        }
    }
}
