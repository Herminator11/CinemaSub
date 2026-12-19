package com.cinemasub.app.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalResources
import com.cinemasub.app.R

/** Einstieg der Untertitelsuche: verbindet ViewModel und Snackbar mit dem zustandslosen [SearchScreen]. */
@Composable
fun FindSubtitlesScreen(vm: FindSubtitlesViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val goBack = { if (!vm.back()) onBack() }

    val resources = LocalResources.current
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is SearchEvent.Added -> {
                    val r = snackbar.showSnackbar(
                        resources.getString(R.string.search_added, event.title),
                        actionLabel = resources.getString(R.string.search_added_open), duration = SnackbarDuration.Long,
                    )
                    if (r == SnackbarResult.ActionPerformed) onOpen(event.id)
                }
                is SearchEvent.DownloadFailed ->
                    snackbar.showSnackbar(resources.getString(R.string.search_download_failed, resources.getString(event.error.messageRes())))
            }
        }
    }
    BackHandler { goBack() }

    SearchScreen(
        state = state,
        configured = vm.configured,
        snackbar = snackbar,
        actions = SearchActions(
            onBack = goBack, onQuery = vm::setQuery, onSearch = vm::search, onSelect = vm::select,
            onSeason = vm::setSeason, onEpisode = vm::setEpisode, onLanguage = vm::setLanguage,
            onLoadSubs = vm::loadSubs, onDownload = vm::download,
        ),
    )
}
