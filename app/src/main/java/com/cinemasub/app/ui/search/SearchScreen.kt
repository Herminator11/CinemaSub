package com.cinemasub.app.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.TmdbMatch
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.cinemaBackground

/** Alle Eingaben des Suchscreens als Callbacks; das ViewModel sitzt nur in [FindSubtitlesScreen]. */
class SearchActions(
    val onBack: () -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onSearch: () -> Unit = {},
    val onSelect: (TmdbMatch) -> Unit = {},
    val onSeason: (String) -> Unit = {},
    val onEpisode: (String) -> Unit = {},
    val onLanguage: (String) -> Unit = {},
    val onLoadSubs: () -> Unit = {},
    val onDownload: (SubdlSubtitle) -> Unit = {},
)

/** Zustandsloser Suchscreen: Titelauswahl, danach Untertitelliste. Wechsel zwischen den Zuständen blenden über. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(state: FindState, configured: Boolean, snackbar: SnackbarHostState, actions: SearchActions) {
    Scaffold(
        modifier = Modifier.cinemaBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search_title), style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.search_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent, titleContentColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val selected = state.selected
            when {
                !configured -> StateMessage(stringResource(R.string.search_not_configured_title), stringResource(R.string.search_not_configured_text))
                selected == null -> TitleStep(state, actions)
                else -> SubtitleStep(state, selected, actions)
            }
        }
    }
}

@Composable
private fun ColumnScope.TitleStep(state: FindState, actions: SearchActions) {
    OutlinedTextField(
        value = state.query, onValueChange = actions.onQuery,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        singleLine = true, label = { Text(stringResource(R.string.search_query_label)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (state.query.isNotEmpty()) IconButton(onClick = { actions.onQuery("") }) {
                Icon(Icons.Rounded.Close, stringResource(R.string.search_query_clear))
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { actions.onSearch() }),
    )
    AnimatedContent(
        targetState = state.titlePhase(), label = "titlePhase", modifier = Modifier.weight(1f),
        transitionSpec = { fadeIn() togetherWith fadeOut() },
    ) { phase ->
        when (phase) {
            TitlePhase.Start -> StateMessage(stringResource(R.string.search_start_title), stringResource(R.string.search_start_text))
            TitlePhase.Loading -> SearchLoading(stringResource(R.string.search_loading))
            TitlePhase.Empty -> StateMessage(stringResource(R.string.search_empty_title), stringResource(R.string.search_empty_text))
            TitlePhase.Error -> SearchErrorMessage(
                stringResource(R.string.search_error_title_tmdb), state.titleError ?: SearchError.Unknown, actions.onSearch,
            )
            TitlePhase.Results -> LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.results, key = { "${it.mediaType}-${it.id}" }) { m -> TitleRow(m, onClick = { actions.onSelect(m) }) }
            }
        }
    }
}
