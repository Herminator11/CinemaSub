package com.cinemasub.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.cinemasub.app.R
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.data.TmdbMatch
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.components.LanguageBadge
import com.cinemasub.app.ui.components.Tag
import com.cinemasub.app.ui.theme.start

/** Treffer der Titelsuche. Mit [onClick] antippbar; ohne ist es die Titelzeile über der Untertitelliste. */
@Composable
fun TitleRow(m: TmdbMatch, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val shape = MaterialTheme.shapes.medium
    val content: @Composable ColumnScope.() -> Unit = { TitleRowContent(m) }
    if (onClick != null) Card(onClick, modifier.fillMaxWidth(), shape = shape, colors = colors, content = content)
    else Card(modifier.fillMaxWidth(), shape = shape, colors = colors, content = content)
}

@Composable
private fun TitleRowContent(m: TmdbMatch) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val posterModifier = Modifier.size(75.dp, 110.dp).clip(MaterialTheme.shapes.medium.start())
        if (m.posterPath != null) {
            AsyncImage(
                model = "${TmdbClient.IMAGE_BASE}${m.posterPath}", contentDescription = null, // dekorativ: der Titel steht daneben
                modifier = posterModifier, contentScale = ContentScale.Crop,
            )
        } else {
            Box(posterModifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Icon(if (m.mediaType == "tv") Icons.Rounded.Tv else Icons.Rounded.Movie, null, Modifier.size(32.dp), tint = AppTheme.TextSecondary)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(m.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                m.year?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Tag(stringResource(if (m.mediaType == "tv") R.string.search_kind_series else R.string.search_kind_movie))
            }
        }
    }
}

/** Ein Untertitel-Treffer; Tippen lädt ihn herunter. [busy] zeigt den Fortschritt, [enabled] sperrt parallele Downloads. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleRow(s: SubdlSubtitle, busy: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val busyText = stringResource(R.string.search_downloading)
    Card(
        onClick = onClick, enabled = enabled && !busy,
        modifier = modifier.fillMaxWidth().then(if (busy) Modifier.semantics { stateDescription = busyText } else Modifier),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface, disabledContainerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.releaseName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 3, overflow = TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    LanguageBadge(s.language)
                    if (s.hearingImpaired) Tag(stringResource(R.string.search_tag_hearing_impaired))
                    if (s.fullSeason) Tag(stringResource(R.string.search_tag_season_pack), highlighted = true)
                    s.fps?.let { Tag(stringResource(R.string.search_tag_fps, it)) }
                    if (s.season != null && s.episode != null) Tag("S%02dE%02d".format(s.season, s.episode))
                    s.author?.let { Text(stringResource(R.string.search_subs_author, it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                else Icon(
                    Icons.Rounded.Download, stringResource(R.string.search_download),
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}
