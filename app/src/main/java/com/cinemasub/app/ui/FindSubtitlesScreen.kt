package com.cinemasub.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.data.TmdbMatch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FindSubtitlesScreen(vm: FindSubtitlesViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    val added by vm.added.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(added) {
        added?.let { event ->
            val r = snackbar.showSnackbar("Hinzugefügt: ${event.title}", actionLabel = "Öffnen", duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) onOpen(event.id)
            vm.addedShown()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let { snackbar.showSnackbar(it) }
    }
    BackHandler { if (!vm.back()) onBack() }

    Scaffold(
        modifier = Modifier.cinemaBackground(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("UNTERTITEL FINDEN", fontFamily = AppTheme.Display, fontSize = 28.sp, letterSpacing = 2.sp) },
                navigationIcon = {
                    IconButton(onClick = { if (!vm.back()) onBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent, titleContentColor = AppTheme.Accent, navigationIconContentColor = AppTheme.TextPrimary,
                ),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (!vm.configured) {
                Text(
                    "Für die Suche fehlen die API-Keys für TMDB und SubDL in der local.properties.",
                    Modifier.padding(24.dp), fontFamily = AppTheme.Body, color = AppTheme.TextSecondary,
                )
                return@Column
            }
            val selected = state.selected
            if (selected == null) {
                OutlinedTextField(
                    value = state.query, onValueChange = vm::setQuery,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true, label = { Text("Film oder Serie") },
                    trailingIcon = { IconButton(onClick = vm::search) { Icon(Icons.Rounded.Search, "Suchen") } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.search() }),
                )
                when {
                    state.searching -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    state.searched && state.results.isEmpty() -> Hint("Nichts gefunden", "Versuche den englischen Originaltitel.")
                    !state.searched -> Hint("Titel eingeben", "Wähle danach den passenden Treffer und lade die Untertitel direkt in die App.")
                    else -> LazyColumn(
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.results, key = { "${it.mediaType}-${it.id}" }) { m -> TitleRow(m) { vm.select(m) } }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { TitleRow(selected, onClick = null) }
                    if (selected.mediaType == "tv") item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                state.season, vm::setSeason, Modifier.weight(1f), label = { Text("Staffel") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            OutlinedTextField(
                                state.episode, vm::setEpisode, Modifier.weight(1f), label = { Text("Folge") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            Button(
                                shape = MaterialTheme.shapes.small,
                                onClick = vm::loadSubs,
                                colors = ButtonDefaults.buttonColors(containerColor = AppTheme.Accent, contentColor = AppTheme.DarkBg),
                            ) { Text("Suchen") }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Languages.all.forEach { (code, label) ->
                                FilterChip(
                                    selected = code == state.language, onClick = { vm.setLanguage(code) },
                                    label = { Text("${Languages.flag(code)}  $label", fontFamily = AppTheme.Body) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = AppTheme.DarkSurface, labelColor = AppTheme.TextSecondary,
                                        selectedContainerColor = AppTheme.Accent, selectedLabelColor = AppTheme.DarkBg,
                                    ),
                                    border = null,
                                )
                            }
                        }
                    }
                    val subs = state.subs
                    when {
                        state.loadingSubs -> item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                        subs == null -> if (selected.mediaType == "tv") item { Hint("Staffel und Folge wählen", "Dann auf „Suchen“ tippen.") }
                        subs.isEmpty() -> item { Hint("Keine Untertitel gefunden", "Wähle eine andere Sprache${if (selected.mediaType == "tv") " oder Folge" else ""}.") }
                        else -> items(subs, key = { it.key }) { s -> SubtitleRow(s, busy = state.downloading == s.key, enabled = state.downloading == null) { vm.download(s) } }
                    }
                    item {
                        Text(
                            "Untertitel von SubDL · Titeldaten von TMDB",
                            Modifier.fillMaxWidth().padding(top = 12.dp), fontFamily = AppTheme.Mono, fontSize = 10.sp,
                            color = AppTheme.TextTertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(title: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontFamily = AppTheme.Display, fontSize = 26.sp, color = AppTheme.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(text, fontFamily = AppTheme.Body, color = AppTheme.TextSecondary)
    }
}

@Composable
private fun TitleRow(m: TmdbMatch, onClick: (() -> Unit)?) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().height(110.dp).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
            if (m.posterPath != null) {
                AsyncImage(
                    model = "${TmdbClient.IMAGE_BASE}${m.posterPath}", contentDescription = m.title,
                    modifier = Modifier.width(75.dp).fillMaxHeight().clip(shape), contentScale = ContentScale.Crop,
                )
            } else Box(Modifier.width(75.dp).fillMaxHeight().clip(shape).background(AppTheme.DarkSurface2), contentAlignment = Alignment.Center) { Text("🎬", fontSize = 26.sp) }
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    m.title, fontFamily = AppTheme.Body, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = AppTheme.TextPrimary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    m.year?.let { Text(it, fontFamily = AppTheme.Mono, fontSize = 11.sp, color = AppTheme.TextSecondary) }
                    Tag(if (m.mediaType == "tv") "SERIE" else "FILM")
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String, highlighted: Boolean = false) {
    Surface(shape = RoundedCornerShape(6.dp), color = if (highlighted) AppTheme.Accent.copy(alpha = 0.16f) else AppTheme.DarkSurface2) {
        Text(
            text, fontFamily = AppTheme.Mono, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold,
            color = if (highlighted) AppTheme.AccentBright else AppTheme.TextSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleRow(s: SubdlSubtitle, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AppTheme.DarkSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    s.releaseName, fontFamily = AppTheme.Body, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = AppTheme.TextPrimary,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(Languages.flag(s.language), fontSize = 13.sp)
                    if (s.hearingImpaired) Tag("HI")
                    if (s.fullSeason) Tag("STAFFELPAKET", highlighted = true)
                    s.fps?.let { Tag("$it FPS") }
                    if (s.season != null && s.episode != null) Tag("S%02dE%02d".format(s.season, s.episode))
                    s.author?.let { Text("von $it", fontFamily = AppTheme.Mono, fontSize = 10.sp, color = AppTheme.TextSecondary) }
                }
            }
            Spacer(Modifier.width(10.dp))
            if (busy) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = AppTheme.Accent)
            else Text("↓", fontSize = 22.sp, color = if (enabled) AppTheme.Accent else AppTheme.TextTertiary)
        }
    }
}
