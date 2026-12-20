package com.cinemasub.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.cinemasub.app.R
import com.cinemasub.app.data.SubtitleFile

/**
 * Einstieg der Bibliothek: sammelt den Zustand aus dem ViewModel, hält Datei-Auswahl, Snackbar und Dialog
 * und reicht alles als [HomeState] + [HomeActions] an das zustandslose [HomeContent] weiter.
 */
@Composable
fun HomeScreen(vm: HomeViewModel, onOpen: (String) -> Unit, onFind: () -> Unit, onSettings: () -> Unit) {
    val all by vm.files.collectAsState()
    val visible by vm.visible.collectAsState()
    val query by vm.query.collectAsState()
    val sort by vm.sort.collectAsState()
    val filter by vm.filter.collectAsState()
    val language by vm.language.collectAsState()
    val expanded by vm.expanded.collectAsState()
    val busy by vm.busy.collectAsState()
    val undo by vm.undo.collectAsState()
    val details by vm.details.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    var posterQuery by remember { mutableStateOf<PosterQueryRequest?>(null) }
    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            val action = message.actionLabel(resources)
            if (action == null) {
                snackbar.showSnackbar(message.text(resources))
                return@collect
            }
            val result = snackbar.showSnackbar(message.text(resources), actionLabel = action, duration = SnackbarDuration.Long)
            if (result != SnackbarResult.ActionPerformed) return@collect
            // Beide Aktionen öffnen die manuelle Titelsuche: „Ändern“ mit dem erkannten Titel, „Titel suchen“ leer
            when (message) {
                is HomeMessage.Recognized -> posterQuery = PosterQueryRequest(message.file)
                is HomeMessage.Unrecognized -> posterQuery = PosterQueryRequest(message.file, initialQuery = "")
                else -> Unit
            }
        }
    }
    LaunchedEffect(undo) {
        undo?.let { event ->
            val result = snackbar.showSnackbar(
                event.message.text(resources), actionLabel = resources.getString(R.string.home_undo), duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) event.undo()
            vm.undoShown()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::import) }
    val context = LocalContext.current
    var videoFor by remember { mutableStateOf<SubtitleFile?>(null) }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { video ->
        val sub = videoFor
        videoFor = null
        if (video != null && sub != null) playWithSubtitle(context, video, sub)
    }

    val actions = remember(vm, onOpen, onFind, onSettings) {
        HomeActions(
            onOpen = onOpen, onFind = onFind, onSettings = onSettings,
            onAddFile = { picker.launch(arrayOf("*/*")) },
            onQuery = vm::setQuery, onSort = vm::setSort, onFilter = vm::setFilter,
            onLanguageFilter = vm::setLanguage, onClearFilters = vm::clearFilters, onToggleGroup = vm::toggleGroup,
            file = FileActions(
                onPlayVideo = { videoFor = it; videoPicker.launch(arrayOf("video/*")) },
                onRefreshPoster = { vm.refreshPoster(it) },
                onEditPosterQuery = { posterQuery = PosterQueryRequest(it) },
                onLanguage = vm::setLanguage,
                onDetails = vm::showDetails,
                onReset = vm::reset,
                onDelete = vm::delete,
            ),
            onRefreshGroupPoster = { g -> g.episodes.firstOrNull()?.let { vm.refreshPoster(it) } },
            onResetGroup = { g -> vm.resetAll(g.episodes, g.title) },
            onDeleteGroup = { g -> vm.deleteAll(g.episodes, g.title) },
        )
    }

    HomeContent(
        state = HomeState(all, visible, query, sort, filter, language, expanded, busy),
        actions = actions,
        snackbar = snackbar,
    )

    posterQuery?.let { request ->
        val f = request.file
        PosterQueryDialog(f, request.initialQuery, onSearch = { vm.refreshPoster(f, it) }, onDismiss = { posterQuery = null })
    }

    details?.let { d ->
        FileDetailsSheet(d, onOpenWith = { if (!openWith(context, d.file)) vm.noAppToOpen() }, onDismiss = vm::hideDetails)
    }
}
