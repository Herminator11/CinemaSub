package com.cinemasub.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import coil3.compose.AsyncImage
import com.cinemasub.app.data.TmdbClient
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.SortMode
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import com.cinemasub.app.data.SubtitleFile
import dev.anilbeesetti.nextplayer.feature.player.PlayerActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel, onOpen: (String) -> Unit, onFind: () -> Unit) {
    val allFiles by vm.files.collectAsState()
    val files by vm.visible.collectAsState()
    val query by vm.query.collectAsState()
    val sort by vm.sort.collectAsState()
    val filter by vm.filter.collectAsState()
    val language by vm.language.collectAsState()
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
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = AppTheme.Body, fontSize = 18.sp, color = AppTheme.TextPrimary),
                            cursorBrush = SolidColor(AppTheme.Accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                            decorationBox = { inner ->
                                Box {
                                    if (query.isEmpty()) Text("Titel suchen …", fontFamily = AppTheme.Body, fontSize = 18.sp, color = AppTheme.TextSecondary)
                                    inner()
                                }
                            },
                        )
                        LaunchedEffect(Unit) { searchFocus.requestFocus() }
                    } else {
                        Text("CINEMASUB", fontFamily = AppTheme.Display, fontSize = 30.sp, letterSpacing = 2.sp)
                    }
                },
                actions = {
                    if (searching) {
                        IconButton(onClick = { vm.setQuery(""); searching = false }) { Icon(Icons.Rounded.Close, "Suche schließen") }
                    } else {
                        IconButton(onClick = { searching = true }) { Icon(Icons.Rounded.Search, "Suchen") }
                    }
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
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("UNTERTITEL FINDEN", fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                }
                ExtendedFloatingActionButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    containerColor = AppTheme.DarkSurface2,
                    contentColor = AppTheme.TextPrimary,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("+  DATEI HINZUFÜGEN", fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                }
            }
        },
    ) { padding ->
        if (allFiles.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Noch keine Untertitel.\nSuche einen Film oder füge eine .srt-Datei hinzu.",
                    fontFamily = AppTheme.Body,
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
                        fontFamily = AppTheme.Mono, fontSize = 11.sp, color = AppTheme.TextSecondary,
                    )
                }
                if (files.isEmpty()) item(key = "empty") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Keine Treffer", fontFamily = AppTheme.Display, fontSize = 28.sp, color = AppTheme.TextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("Passe Suche oder Filter an.", fontFamily = AppTheme.Body, color = AppTheme.TextSecondary)
                        if (filtering) TextButton(onClick = { vm.clearFilters() }) { Text("Filter zurücksetzen") }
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
                items(files.filter { it.id != resume?.id }, key = { it.id }) { f ->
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
            }
        }
    }

    posterQueryFor?.let { f ->
        var query by remember(f.id) { mutableStateOf(f.mediaTitle ?: f.name.substringBeforeLast('.')) }
        AlertDialog(
            onDismissRequest = { posterQueryFor = null },
            containerColor = AppTheme.DarkSurface,
            title = { Text("Film oder Serie suchen", fontFamily = AppTheme.Display, fontSize = 24.sp, color = AppTheme.TextPrimary) },
            text = { OutlinedTextField(query, { query = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { vm.refreshPoster(f, query); posterQueryFor = null }) { Text("Suchen") }
            },
            dismissButton = { TextButton(onClick = { posterQueryFor = null }) { Text("Abbrechen") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileCard(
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().height(110.dp).combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val posterShape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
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
                Text(
                    f.mediaTitle ?: f.name,
                    fontFamily = AppTheme.Body,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    f.releaseYear?.let {
                        Text(it, fontFamily = AppTheme.Mono, fontSize = 11.sp, color = AppTheme.TextSecondary)
                        Text("\u00B7", color = AppTheme.TextTertiary, fontSize = 12.sp)
                    }
                    f.mediaType?.let {
                        Surface(shape = RoundedCornerShape(6.dp), color = AppTheme.DarkSurface2) {
                            Text(
                                if (it == "tv") "SERIE" else "FILM",
                                fontFamily = AppTheme.Mono, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold,
                                color = AppTheme.TextSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(Languages.flag(f.language), fontSize = 13.sp)
                }
                val progress = if (f.lastPositionMs > 0) "Zuletzt bei ${formatClock(f.lastPositionMs)}" else "Noch nicht gestartet"
                val sync = if (f.offsetMs != 0L) " · Sync ${formatOffset(f.offsetMs)}" else ""
                Text(
                    progress + sync,
                    fontFamily = AppTheme.Mono, fontSize = 10.sp, color = AppTheme.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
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

/** Opens the NextPlayer-based video player with [video] and the given subtitle file preselected. */
private fun playWithSubtitle(context: android.content.Context, video: Uri, sub: SubtitleFile) {
    val subUri = Uri.parse(sub.uri)
    val intent = Intent(Intent.ACTION_VIEW)
        .setClass(context, PlayerActivity::class.java)
        .setDataAndType(video, "video/*")
        .putExtra("title", sub.name.substringBeforeLast('.'))
        .putExtra("subs", arrayOf<android.os.Parcelable>(subUri))
        .putExtra("subs.name", arrayOf(sub.name))
        .putExtra("subs.enable", arrayOf<android.os.Parcelable>(subUri))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(intent)
}


/** Große Kachel für den zuletzt gelesenen Titel: ein Tipp, und es geht an der gemerkten Stelle weiter. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResumeCard(
    f: SubtitleFile, onOpen: () -> Unit,
    onPlayVideo: () -> Unit, onRefreshPoster: () -> Unit, onEditPosterQuery: () -> Unit,
    onLanguage: (String?) -> Unit, onReset: () -> Unit, onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface2),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppTheme.Hairline),
        modifier = Modifier.fillMaxWidth().height(110.dp).combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val posterShape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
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
                Text("WEITERLESEN", fontFamily = AppTheme.Mono, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = AppTheme.Accent)
                Text(
                    f.mediaTitle ?: f.name, fontFamily = AppTheme.Body, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text("Bei ${formatClock(f.lastPositionMs)}", fontFamily = AppTheme.Mono, fontSize = 11.sp, color = AppTheme.TextSecondary)
            }
            Box(
                Modifier.padding(end = 14.dp).size(46.dp).clip(RoundedCornerShape(23.dp)).background(AppTheme.Accent),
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


@Composable
private fun FilterBar(
    filter: LibraryFilter, onFilter: (LibraryFilter) -> Unit,
    languages: List<String>, language: String?, onLanguage: (String?) -> Unit,
) {
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = AppTheme.DarkSurface, labelColor = AppTheme.TextSecondary,
        selectedContainerColor = AppTheme.Accent, selectedLabelColor = AppTheme.DarkBg,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(LibraryFilter.entries.toList()) { f ->
            FilterChip(
                selected = f == filter, onClick = { onFilter(f) },
                label = { Text(f.label, fontFamily = AppTheme.Body, fontWeight = FontWeight.Medium) },
                colors = colors, border = null,
            )
        }
        if (languages.size > 1) items(languages) { code ->
            FilterChip(
                selected = code == language, onClick = { onLanguage(if (code == language) null else code) },
                label = { Text(Languages.flag(code)) }, colors = colors, border = null,
            )
        }
    }
}


/** Kontextmenü (langer Druck) – gemeinsam für normale Karten und die „Weiterlesen“-Kachel. */
@Composable
private fun FileMenu(
    expanded: Boolean, onDismiss: () -> Unit,
    onPlayVideo: () -> Unit, onRefreshPoster: () -> Unit, onEditPosterQuery: () -> Unit,
    onLanguage: (String?) -> Unit, onReset: () -> Unit, onDelete: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = AppTheme.DarkSurface2) {
        DropdownMenuItem(text = { Text("Mit Video abspielen") }, onClick = { onPlayVideo(); onDismiss() })
        DropdownMenuItem(text = { Text("Poster neu suchen") }, onClick = { onRefreshPoster(); onDismiss() })
        DropdownMenuItem(text = { Text("Titel manuell suchen…") }, onClick = { onEditPosterQuery(); onDismiss() })
        HorizontalDivider(color = AppTheme.Hairline)
        Languages.all.forEach { (code, label) ->
            DropdownMenuItem(text = { Text("${Languages.flag(code)}  $label") }, onClick = { onLanguage(code); onDismiss() })
        }
        HorizontalDivider(color = AppTheme.Hairline)
        DropdownMenuItem(text = { Text("Zurücksetzen (Position, Sync, Tempo)") }, onClick = { onReset(); onDismiss() })
        DropdownMenuItem(text = { Text("Aus Liste entfernen") }, onClick = { onDelete(); onDismiss() })
    }
}
