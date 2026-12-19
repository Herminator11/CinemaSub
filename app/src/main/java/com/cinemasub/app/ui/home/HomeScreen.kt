package com.cinemasub.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.Single
import com.cinemasub.app.data.SortMode
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.cinemaBackground
import com.cinemasub.app.ui.theme.CinemaType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel, onOpen: (String) -> Unit, onFind: () -> Unit, onSettings: () -> Unit) {
    val allFiles by vm.files.collectAsState()
    val files by vm.visible.collectAsState()
    val query by vm.query.collectAsState()
    val sort by vm.sort.collectAsState()
    val filter by vm.filter.collectAsState()
    val language by vm.language.collectAsState()
    val expanded by vm.expanded.collectAsState()
    var searching by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val filtering = query.isNotBlank() || filter != LibraryFilter.ALL || language != null
    val message by vm.message.collectAsState()
    val undo by vm.undo.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.messageShown() }
    }
    LaunchedEffect(undo) {
        undo?.let { event ->
            val result = snackbar.showSnackbar(event.message, actionLabel = "Rückgängig", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) event.undo()
            vm.undoShown()
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.import(it) { } }
    }

    val context = LocalContext.current
    var videoFor by remember { mutableStateOf<SubtitleFile?>(null) }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { video ->
        val sub = videoFor
        videoFor = null
        if (video != null && sub != null) playWithSubtitle(context, video, sub)
    }
    var posterQueryFor by remember { mutableStateOf<SubtitleFile?>(null) }

    Scaffold(
        modifier = Modifier.cinemaBackground(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    if (searching) {
                        BasicTextField(
                            value = query, onValueChange = vm::setQuery, singleLine = true,
                            textStyle = CinemaType.bodyXLarge.copy(color = AppTheme.TextPrimary),
                            cursorBrush = SolidColor(AppTheme.Accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                            decorationBox = { inner ->
                                Box {
                                    if (query.isEmpty()) Text("Titel suchen …", style = CinemaType.bodyXLarge, color = AppTheme.TextSecondary)
                                    inner()
                                }
                            },
                        )
                        LaunchedEffect(Unit) { searchFocus.requestFocus() }
                    } else {
                        Text("CINEMASUB", style = MaterialTheme.typography.headlineLarge)
                    }
                },
                actions = {
                    if (searching) {
                        IconButton(onClick = { vm.setQuery(""); searching = false }) { Icon(Icons.Rounded.Close, "Suche schließen") }
                    } else {
                        IconButton(onClick = { searching = true }) { Icon(Icons.Rounded.Search, "Suchen") }
                    }
                    IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, "Einstellungen") }
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, "Sortieren") }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }, containerColor = AppTheme.DarkSurface2) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text((if (mode == sort) "✓  " else "     ") + mode.label) },
                                    onClick = { vm.setSort(mode); sortMenu = false },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent, titleContentColor = AppTheme.Accent,
                    actionIconContentColor = AppTheme.TextPrimary,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExtendedFloatingActionButton(
                    onClick = onFind,
                    containerColor = AppTheme.Accent,
                    contentColor = AppTheme.DarkBg,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text("UNTERTITEL FINDEN", style = CinemaType.monoAction)
                }
                ExtendedFloatingActionButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    containerColor = AppTheme.DarkSurface2,
                    contentColor = AppTheme.TextPrimary,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text("+  DATEI HINZUFÜGEN", style = CinemaType.monoAction)
                }
            }
        },
    ) { padding ->
        if (allFiles.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Noch keine Untertitel.\nSuche einen Film oder füge eine .srt-Datei hinzu.",
                    color = AppTheme.TextSecondary,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "filters") {
                    FilterBar(
                        filter = filter, onFilter = vm::setFilter,
                        languages = allFiles.mapNotNull { it.language }.distinct(), language = language, onLanguage = vm::setLanguage,
                    )
                }
                item(key = "count") {
                    Text(
                        if (files.size == allFiles.size) "${allFiles.size} Titel" else "${files.size} von ${allFiles.size} Titeln",
                        style = MaterialTheme.typography.labelMedium, color = AppTheme.TextSecondary,
                    )
                }
                if (files.isEmpty()) item(key = "empty") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Keine Treffer", style = CinemaType.emptyTitle, color = AppTheme.TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("Passe Suche oder Filter an.", style = MaterialTheme.typography.bodyLarge, color = AppTheme.TextSecondary)
                        if (filtering) TextButton(shape = MaterialTheme.shapes.small, onClick = { vm.clearFilters() }) { Text("Filter zurücksetzen") }
                    }
                }
                // Zuletzt gelesener Titel (unabhängig von der Sortierung); sichtbar, solange er zu Suche und Filter passt
                val resume = allFiles.filter { it.lastUsedAt != null }.maxByOrNull { it.lastUsedAt!! }
                    ?.takeIf { r -> r.lastPositionMs > 0 && files.any { it.id == r.id } }
                if (resume != null) item(key = "resume-${resume.id}") {
                    ResumeCard(
                        resume,
                        onOpen = { onOpen(resume.id) },
                        onPlayVideo = { videoFor = resume; videoPicker.launch(arrayOf("video/*")) },
                        onRefreshPoster = { vm.refreshPoster(resume) },
                        onEditPosterQuery = { posterQueryFor = resume },
                        onLanguage = { vm.setLanguage(resume, it) },
                        onReset = { vm.reset(resume) },
                        onDelete = { vm.delete(resume) },
                    )
                }
                // Serien mit mehreren Folgen werden zu einer Gruppe; die Weiterlesen-Kachel nimmt nur Einzeltitel heraus
                val rows: List<ListRow> = SeriesGrouping.group(files).flatMap { item ->
                    when (item) {
                        is Single -> if (item.file.id == resume?.id) emptyList<ListRow>() else listOf<ListRow>(ListRow.One(item.file))
                        is SeriesGroup -> buildList<ListRow> {
                            add(ListRow.Group(item, item.key in expanded))
                            if (item.key in expanded) item.episodes.forEach { add(ListRow.Episode(it)) }
                        }
                    }
                }
                items(rows, key = { it.key }) { row ->
                    when (row) {
                        is ListRow.One -> {
                            val f = row.file
                            FileCard(
                                f,
                                onOpen = { onOpen(f.id) },
                                onPlayVideo = { videoFor = f; videoPicker.launch(arrayOf("video/*")) },
                                onRefreshPoster = { vm.refreshPoster(f) },
                                onEditPosterQuery = { posterQueryFor = f },
                                onReset = { vm.reset(f) },
                                onDelete = { vm.delete(f) },
                                onLanguage = { vm.setLanguage(f, it) },
                            )
                        }
                        is ListRow.Group -> GroupCard(
                            row.group, row.expanded,
                            onToggle = { vm.toggleGroup(row.group.key) },
                            onRefreshPoster = { row.group.episodes.firstOrNull()?.let { vm.refreshPoster(it) } },
                            onResetAll = { vm.resetAll(row.group.episodes, row.group.title) },
                            onDeleteAll = { vm.deleteAll(row.group.episodes, row.group.title) },
                        )
                        is ListRow.Episode -> {
                            val f = row.file
                            EpisodeCard(
                                f,
                                onOpen = { onOpen(f.id) },
                                onPlayVideo = { videoFor = f; videoPicker.launch(arrayOf("video/*")) },
                                onRefreshPoster = { vm.refreshPoster(f) },
                                onEditPosterQuery = { posterQueryFor = f },
                                onReset = { vm.reset(f) },
                                onDelete = { vm.delete(f) },
                                onLanguage = { vm.setLanguage(f, it) },
                            )
                        }
                    }
                }
            }
        }
    }

    posterQueryFor?.let { f ->
        var query by remember(f.id) { mutableStateOf(f.mediaTitle ?: f.name.substringBeforeLast('.')) }
        AlertDialog(
            onDismissRequest = { posterQueryFor = null },
            containerColor = AppTheme.DarkSurface,
            title = { Text("Film oder Serie suchen", style = MaterialTheme.typography.headlineSmall, color = AppTheme.TextPrimary) },
            text = { OutlinedTextField(query, { query = it }, singleLine = true) },
            confirmButton = {
                TextButton(shape = MaterialTheme.shapes.small, onClick = { vm.refreshPoster(f, query); posterQueryFor = null }) { Text("Suchen") }
            },
            dismissButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = { posterQueryFor = null }) { Text("Abbrechen") } },
        )
    }
}
