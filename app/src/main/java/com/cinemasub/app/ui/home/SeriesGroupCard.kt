package com.cinemasub.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.components.Tag
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.theme.CinemaType

/** Serienkarte: Tipp klappt die Folgen auf oder zu; der Pfeil dreht sich nur als Antwort darauf (H-N3). */
@Composable
internal fun SeriesGroupCard(
    g: SeriesGroup,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRefreshPoster: () -> Unit,
    onResetAll: () -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleLabel = stringResource(if (expanded) R.string.home_action_collapse else R.string.home_action_expand)
    val arrow by animateFloatAsState(if (expanded) 0f else -90f, label = "arrow")
    MediaCard(
        posterPath = g.posterPath, placeholder = Icons.Rounded.Tv,
        onClick = onToggle, onClickLabel = toggleLabel,
        stateDescription = stringResource(if (expanded) R.string.home_state_expanded else R.string.home_state_collapsed),
        menuDescription = stringResource(R.string.home_actions_for, g.title),
        menuItems = { close ->
            MenuItem(toggleLabel, if (expanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore, close, onToggle)
            MenuItem(stringResource(R.string.home_menu_refresh_poster), Icons.Rounded.ImageSearch, close, onRefreshPoster)
            HorizontalDivider(color = AppTheme.Hairline)
            MenuItem(stringResource(R.string.home_menu_reset_all), Icons.Rounded.RestartAlt, close, onResetAll)
            MenuItem(stringResource(R.string.home_menu_remove_all), Icons.Rounded.DeleteOutline, close, onDeleteAll)
        },
        modifier = modifier,
        trailing = {
            // Zustand liest TalkBack über stateDescription der Karte; der Pfeil ist nur Optik und neutral (H-N4).
            Icon(
                Icons.Rounded.ExpandMore, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.rotate(arrow),
            )
        },
    ) {
        Text(g.title, style = CinemaType.cardTitle, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            g.year?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MetaDot()
            }
            Tag(stringResource(R.string.home_tag_episodes, g.episodes.size), highlighted = true)
            if (g.seasons.isNotEmpty()) {
                Text(
                    if (g.seasons.size == 1) stringResource(R.string.home_season_one, g.seasons.first())
                    else stringResource(R.string.home_season_range, g.seasons.first(), g.seasons.last()),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val last = g.lastUsed
        Text(
            last?.let {
                stringResource(
                    R.string.home_group_last,
                    SeriesGrouping.episodeOf(it)?.label ?: stringResource(R.string.home_episode_fallback),
                    formatClock(it.lastPositionMs),
                )
            } ?: stringResource(R.string.home_progress_none),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
