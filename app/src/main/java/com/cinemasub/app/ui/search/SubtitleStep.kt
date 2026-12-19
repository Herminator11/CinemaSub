package com.cinemasub.app.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.TmdbMatch
import com.cinemasub.app.ui.theme.CinemaType

/** Zweiter Schritt: gewählter Titel, (bei Serien) Staffel/Folge, Sprache und die Liste der Untertitel. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleStep(state: FindState, selected: TmdbMatch, actions: SearchActions) {
    val isSeries = selected.mediaType == "tv"
    val phase = state.subsPhase()
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { TitleRow(selected, onClick = null) }
        if (isSeries) item { EpisodePicker(state, actions) }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Languages.all.forEach { (code, label) ->
                    FilterChip(
                        selected = code == state.language, onClick = { actions.onLanguage(code) },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }
        if (phase == SubsPhase.Results) {
            items(state.subs.orEmpty(), key = { it.key }) { s ->
                SubtitleRow(s, busy = state.downloading == s.key, enabled = state.downloading == null, onClick = { actions.onDownload(s) })
            }
        } else item(key = "status") {
            AnimatedContent(targetState = phase, label = "subsPhase", transitionSpec = { fadeIn() togetherWith fadeOut() }) { p ->
                when (p) {
                    SubsPhase.Loading -> SearchLoading(stringResource(R.string.search_subs_loading))
                    SubsPhase.Error -> SearchErrorMessage(
                        stringResource(R.string.search_error_title_subdl), state.subsError ?: SearchError.Unknown, actions.onLoadSubs,
                    )
                    SubsPhase.Empty -> StateMessage(
                        stringResource(R.string.search_subs_empty_title),
                        stringResource(if (isSeries) R.string.search_subs_empty_series else R.string.search_subs_empty_movie),
                    )
                    // Filme laden sofort; nur Serien warten auf „Suchen“. Die Lücke davor bleibt leer.
                    SubsPhase.Prompt -> if (isSeries) StateMessage(stringResource(R.string.search_subs_prompt_title), stringResource(R.string.search_subs_prompt_text))
                    SubsPhase.Results -> Unit
                }
            }
        }
        item {
            Text(
                stringResource(R.string.search_sources), Modifier.fillMaxWidth().padding(top = 12.dp),
                style = CinemaType.captionSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EpisodePicker(state: FindState, actions: SearchActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            state.season, actions.onSeason, Modifier.weight(1f), label = { Text(stringResource(R.string.search_season)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            state.episode, actions.onEpisode, Modifier.weight(1f), label = { Text(stringResource(R.string.search_episode)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Button(onClick = actions.onLoadSubs, shape = MaterialTheme.shapes.small) { Text(stringResource(R.string.search_action_search)) }
    }
}
