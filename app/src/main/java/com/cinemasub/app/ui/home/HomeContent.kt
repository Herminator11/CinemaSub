package com.cinemasub.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.ui.cinemaBackground
import com.cinemasub.app.ui.theme.CinemaType
import kotlinx.coroutines.delay

/** Platz unter der letzten Karte: FAB (56 dp) + Rand (16 dp) + Luft, damit nichts verdeckt bleibt (H-F2). */
private val FabClearance = 96.dp
/** Querformat: Der FAB schrumpft zum Symbol, die Karten lassen rechts seine Spalte frei (Gerätetest 20.12.). */
private val FabColumn = 88.dp
private val CompactHeight = 480.dp

/** Bibliothek ohne ViewModel: zeigt [state] und meldet Eingaben über [actions]. */
@Composable
fun HomeContent(state: HomeState, actions: HomeActions, snackbar: SnackbarHostState = remember { SnackbarHostState() }) {
    var searching by rememberSaveable { mutableStateOf(false) }
    val closeSearch = { actions.onQuery(""); searching = false }
    BackHandler(enabled = searching) { closeSearch() } // H-F8
    val hasFiles = !state.all.isNullOrEmpty()
    // Im Querformat passt die Liste oft ohne Scrollen auf den Schirm; der untere Abstand hilft dann nicht.
    val compactHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < CompactHeight

    Scaffold(
        modifier = Modifier.cinemaBackground(),
        containerColor = Color.Transparent,
        topBar = {
            HomeTopBar(
                searching = searching, onSearchingChange = { if (it) searching = true else closeSearch() },
                query = state.query, onQuery = actions.onQuery,
                sort = state.sort, onSort = actions.onSort,
                onAddFile = actions.onAddFile, onSettings = actions.onSettings,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            // Ein FAB für die Hauptaktion (H-E7, H-U5); in der leeren Bibliothek stehen die Knöpfe im Leer-Zustand.
            if (hasFiles) {
                val findLabel = stringResource(R.string.home_find)
                ExtendedFloatingActionButton(
                    onClick = actions.onFind,
                    // Material 3 1.5.0-alpha15 blendet den FAB-Text für TalkBack aus (ClearAndSetSemantics).
                    // Die Beschriftung hängt deshalb am Symbol, das mit dem Knopf verschmilzt; sonst hieße er
                    // nur „Schaltfläche" (Gerätetest 20.12.).
                    icon = { Icon(Icons.Rounded.Search, contentDescription = findLabel) },
                    text = { Text(findLabel.uppercase(), style = CinemaType.monoAction) },
                    expanded = !compactHeight,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val all = state.all
            when {
                all == null -> LoadingState(Modifier.align(Alignment.Center))
                all.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.Subtitles,
                    title = stringResource(R.string.home_empty_title),
                    text = stringResource(R.string.home_empty_text),
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                ) {
                    Button(onClick = actions.onFind, shape = MaterialTheme.shapes.small) {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                        Text(stringResource(R.string.home_find), Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = actions.onAddFile, shape = MaterialTheme.shapes.small) {
                        Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null)
                        Text(stringResource(R.string.home_add_file), Modifier.padding(start = 8.dp))
                    }
                }
                else -> LibraryList(all, state, actions, endPadding = if (compactHeight) FabColumn else 16.dp)
            }
            // Import oder Poster-Suche läuft (H-F6, H-F7): dünner Balken oben, verschiebt nichts.
            if (state.busy) {
                val busy = stringResource(R.string.home_busy)
                LinearProgressIndicator(
                    Modifier.fillMaxWidth().align(Alignment.TopCenter).semantics { contentDescription = busy },
                    color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }
}

/** Lade-Zustand (H-F1): erst nach kurzer Zeit ein Kreis, damit beim schnellen Start nichts aufblitzt. */
@Composable
private fun LoadingState(modifier: Modifier) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(400); show = true }
    if (show) {
        val label = stringResource(R.string.home_loading)
        CircularProgressIndicator(modifier.semantics { contentDescription = label }, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun LibraryList(all: List<SubtitleFile>, state: HomeState, actions: HomeActions, endPadding: Dp) {
    val visible = state.visible
    val (resume, rows) = remember(all, visible, state.expanded) { libraryRows(all, visible, state.expanded) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = endPadding, bottom = FabClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "filters") {
            FilterBar(
                filter = state.filter, onFilter = actions.onFilter,
                languages = all.mapNotNull { it.language }.distinct(), language = state.language, onLanguage = actions.onLanguageFilter,
            )
        }
        item(key = "count") {
            Text(
                if (visible.size == all.size) pluralStringResource(R.plurals.home_count_all, all.size, all.size)
                else pluralStringResource(R.plurals.home_count_filtered, all.size, visible.size, all.size),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.animateItem(),
            )
        }
        if (visible.isEmpty()) item(key = "empty") {
            EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = stringResource(R.string.home_no_results_title),
                text = stringResource(R.string.home_no_results_text),
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp).animateItem(),
            ) {
                if (state.filtering) {
                    TextButton(shape = MaterialTheme.shapes.small, onClick = actions.onClearFilters) {
                        Text(stringResource(R.string.home_clear_filters))
                    }
                }
            }
        }
        if (resume != null) item(key = "resume-${resume.id}") {
            ResumeCard(resume, onOpen = { actions.onOpen(resume.id) }, actions = actions.file, modifier = Modifier.animateItem())
        }
        // Bewegung nur als Folge einer Eingabe (Filter, Sortierung, Auf-/Zuklappen, Löschen) – H-N2
        items(rows, key = { it.key }) { row ->
            val item = Modifier.animateItem()
            when (row) {
                is ListRow.One -> FileCard(row.file, onOpen = { actions.onOpen(row.file.id) }, actions = actions.file, modifier = item)
                is ListRow.Group -> SeriesGroupCard(
                    row.group, row.expanded,
                    onToggle = { actions.onToggleGroup(row.group.key) },
                    onRefreshPoster = { actions.onRefreshGroupPoster(row.group) },
                    onResetAll = { actions.onResetGroup(row.group) },
                    onDeleteAll = { actions.onDeleteGroup(row.group) },
                    modifier = item,
                )
                is ListRow.Episode -> EpisodeCard(row.file, onOpen = { actions.onOpen(row.file.id) }, actions = actions.file, modifier = item)
            }
        }
    }
}
