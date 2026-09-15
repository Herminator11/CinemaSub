package com.cinemasub

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cinemasub.data.SubtitleFileEntity
import com.cinemasub.library.LibraryViewModel
import com.cinemasub.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { CinemaSubApp() } }
    }
}

private sealed interface Screen { data object Library : Screen; data class Player(val fileId: String) : Screen }

@Composable
private fun CinemaSubApp() {
    var screen by remember { mutableStateOf<Screen>(Screen.Library) }
    val playerViewModel: PlayerViewModel = viewModel()
    val playerState by playerViewModel.state.collectAsState()
    LaunchedEffect(playerState.playing) {
        while (playerState.playing) {
            playerViewModel.tick(System.nanoTime())
            delay(33)
        }
    }
    when (val current = screen) {
        Screen.Library -> LibraryScreen(
            onOpen = { screen = Screen.Player(it) },
            activePlayer = playerState.file?.let { activeFile ->
                { screen = Screen.Player(activeFile.id) }
            },
            playerState = playerState,
            onTogglePlayback = { playerViewModel.toggle(System.nanoTime()) }
        )
        is Screen.Player -> PlayerScreen(
            current.fileId,
            onBack = { screen = Screen.Library },
            viewModel = playerViewModel
        )
    }
}

@Composable
private fun LibraryScreen(
    onOpen: (String) -> Unit,
    activePlayer: (() -> Unit)?,
    playerState: com.cinemasub.player.PlayerState,
    onTogglePlayback: () -> Unit,
    viewModel: LibraryViewModel = viewModel()
) {
    val files by viewModel.files.collectAsState()
    var error by remember { mutableStateOf<String?>(null) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.import(it) { message -> error = message } } }
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF101010)) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("CinemaSub", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Dein synchronisierter Kino-Untertitelbegleiter", color = Color(0xFFBDBDBD), modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(28.dp))
            Button(onClick = { picker.launch(arrayOf("application/x-subrip", "text/plain", "text/*")) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Untertiteldatei hinzufügen")
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
            Spacer(Modifier.height(20.dp))
            if (files.isEmpty()) EmptyLibrary(Modifier.weight(1f)) else LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(files, key = { it.id }) { file ->
                    SubtitleFileCard(
                        file = file,
                        onOpen = onOpen,
                        onRename = { viewModel.rename(file, it) },
                        onDelete = { viewModel.delete(file.id) }
                    )
                }
            }
            if (playerState.file != null && activePlayer != null) {
                MiniPlayer(playerState, onOpen = activePlayer, onTogglePlayback = onTogglePlayback)
            }
        }
    }
}

@Composable
private fun EmptyLibrary(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().padding(bottom = 100.dp), contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Noch keine Untertiteldateien", color = Color.White, fontWeight = FontWeight.SemiBold)
        Text("Importiere eine .srt-Datei, um den Kino-Modus zu starten.", color = Color(0xFFBDBDBD), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubtitleFileCard(
    file: SubtitleFileEntity,
    onOpen: (String) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit
) {
    var editing by remember(file.id) { mutableStateOf(false) }
    var editedName by remember(file.id, file.name) { mutableStateOf(file.name) }
    val dismissState = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
        if (value == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
            false
        } else false
    })
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error).padding(horizontal = 20.dp), contentAlignment = Alignment.CenterEnd) {
                Icon(Icons.Default.Delete, contentDescription = "Titel löschen", tint = Color.White)
            }
        },
        enableDismissFromStartToEnd = false
    ) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202020)), onClick = { if (!editing) onOpen(file.id) }) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (editing) {
                    OutlinedTextField(value = editedName, onValueChange = { editedName = it }, singleLine = true, label = { Text("Titel") })
                } else {
                    Text(file.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Text("Offset ${formatSigned(file.offsetMs)} · ${file.playbackSpeed}×", color = Color(0xFFBDBDBD), fontSize = 13.sp)
            }
            if (editing) {
                TextButton(onClick = { onRename(editedName); editing = false }) { Text("Speichern") }
            } else {
                IconButton(onClick = { editing = true }) { Icon(Icons.Default.Edit, contentDescription = "Titel umbenennen") }
            }
        }
    }
    }
}

@Composable
private fun MiniPlayer(state: com.cinemasub.player.PlayerState, onOpen: () -> Unit, onTogglePlayback: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF292929)),
        onClick = onOpen
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(state.file?.name.orEmpty(), color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("${formatTime(state.effectivePositionMs)} · ${if (state.playing) "Läuft weiter" else "Pausiert"}", color = Color(0xFFBDBDBD), fontSize = 13.sp)
            }
            FilledIconButton(onClick = onTogglePlayback) {
                Icon(if (state.playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Wiedergabe umschalten")
            }
        }
    }
}

@Composable
private fun PlayerScreen(fileId: String, onBack: () -> Unit, viewModel: PlayerViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val window = (LocalContext.current as ComponentActivity).window
    var controls by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf((state.file?.brightnessPercent ?: 20) / 100f) }
    LaunchedEffect(fileId) { viewModel.load(fileId) }
    BackHandler { viewModel.persist(); onBack() }
    LaunchedEffect(controls, locked) { if (controls && !locked) { delay(4_000); controls = false } }
    DisposableEffect(state.file?.keepScreenOn) {
        if (state.file?.keepScreenOn != false) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(brightness) {
        val original = window.attributes.screenBrightness
        window.attributes = window.attributes.apply { screenBrightness = brightness.coerceIn(0.01f, 1f) }
        onDispose { window.attributes = window.attributes.apply { screenBrightness = original } }
    }
    val file = state.file ?: return Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { Text("Lade Untertitel …", color = Color.White) }
    PlayerContent(state, file, controls, locked,
        onBack = { viewModel.persist(); onBack() },
        onControls = { controls = true },
        onToggleLock = { locked = !locked; controls = true },
        onJump = { viewModel.jump(it, System.nanoTime()) },
        onToggle = { viewModel.toggle(System.nanoTime()) },
        onSeek = { viewModel.seek(it, System.nanoTime()) },
        onOffset = { viewModel.adjustOffset(it, System.nanoTime()) },
        onSpeed = { viewModel.setSpeed(it, System.nanoTime()) },
        onFont = { viewModel.setFontSize(it) },
        onKeep = { viewModel.setKeepScreenOn(it) },
        onBrightness = { value -> brightness = value; viewModel.setBrightness((value * 100).toInt()) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerContent(
    state: com.cinemasub.player.PlayerState, file: SubtitleFileEntity, controls: Boolean, locked: Boolean,
    onBack: () -> Unit, onControls: () -> Unit, onToggleLock: () -> Unit, onJump: (Long) -> Unit, onToggle: () -> Unit,
    onSeek: (Long) -> Unit, onOffset: (Long) -> Unit, onSpeed: (Float) -> Unit, onFont: (Int) -> Unit,
    onKeep: (Boolean) -> Unit, onBrightness: (Float) -> Unit
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    Box(Modifier.fillMaxSize().background(Color.Black)
        .pointerInput(locked) { if (!locked) detectTapGestures(onTap = { onControls() }, onDoubleTap = { onToggle() }) }
        .pointerInput(locked) { if (!locked) detectDragGestures(onDragStart = { dragX = 0f; dragY = 0f }, onDragEnd = {
            if (abs(dragX) > abs(dragY) && abs(dragX) > 80) onJump(if (dragX > 0) 5_000 else -5_000)
        }) { change, amount -> change.consume(); dragX += amount.x; dragY += amount.y; if (change.position.x < 300 && abs(dragY) > 40) onBrightness((file.brightnessPercent ?: 20) / 100f - dragY / 1200f) } }
    ) {
        Text(formatTime(state.effectivePositionMs), color = Color(0xFFBDBDBD), modifier = Modifier.align(Alignment.TopCenter).padding(top = 34.dp), fontSize = 16.sp)
        Column(Modifier.align(Alignment.Center).padding(horizontal = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(state.activeEntry?.text ?: "", color = Color.White, fontSize = file.fontSizeSp.sp, lineHeight = (file.fontSizeSp + 8).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.shadow(8.dp))
            Text(state.activeEntry?.let { "Untertitel #${it.sequence} · ${formatTime(it.startTimeMs)}" } ?: "", color = Color(0xFF999999), modifier = Modifier.padding(top = 14.dp))
        }
        if (locked) Text("Bedienung gesperrt · Schloss gedrückt halten", color = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp))
        if (controls) PlayerControls(state, file, locked, onBack, onToggleLock, onJump, onToggle, onSeek, onOffset, onSpeed, onFont, onKeep)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerControls(state: com.cinemasub.player.PlayerState, file: SubtitleFileEntity, locked: Boolean, onBack: () -> Unit, onToggleLock: () -> Unit, onJump: (Long) -> Unit, onToggle: () -> Unit, onSeek: (Long) -> Unit, onOffset: (Long) -> Unit, onSpeed: (Float) -> Unit, onFont: (Int) -> Unit, onKeep: (Boolean) -> Unit) {
    Box(Modifier.fillMaxSize()) { Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color(0xCC101010)).padding(16.dp)) {
        if (!locked) {
            Slider(value = state.basePositionMs.toFloat().coerceAtMost(state.durationMs.toFloat()), onValueChange = { onSeek(it.toLong()) }, valueRange = 0f..state.durationMs.toFloat())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                JumpButton("−5s") { onJump(-5_000) }; JumpButton("−1s") { onJump(-1_000) }
                FilledIconButton(onClick = onToggle) { Icon(if (state.playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Wiedergabe") }
                JumpButton("+1s") { onJump(1_000) }; JumpButton("+5s") { onJump(5_000) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                listOf(1f, 2f, 4f).forEach { speed -> TextButton(onClick = { onSpeed(speed) }) { Text("${speed.toInt()}×", color = if (file.playbackSpeed == speed) Color.White else Color.Gray) } }
                TextButton(onClick = { onOffset(-1_000) }) { Text("Offset −1s") }; TextButton(onClick = { onOffset(1_000) }) { Text("+1s") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { onFont(file.fontSizeSp - 8) }) { Text("A−") }; TextButton(onClick = { onFont(file.fontSizeSp + 8) }) { Text("A+") }
                TextButton(onClick = { onKeep(!file.keepScreenOn) }) { Text(if (file.keepScreenOn) "Bildschirm an" else "Bildschirm aus") }
                TextButton(onClick = onBack) { Text("Bibliothek") }
            }
        }
        IconButton(modifier = Modifier.align(Alignment.CenterHorizontally).combinedClickable(onClick = {}, onLongClick = onToggleLock), onClick = {}) { Icon(if (locked) Icons.Default.Lock else Icons.Default.LockOpen, "Sperren", tint = Color.White) }
    } }
}

@Composable private fun JumpButton(label: String, onClick: () -> Unit) = OutlinedButton(onClick = onClick) { Text(label) }
private fun formatTime(ms: Long): String { val total = (ms / 1_000).coerceAtLeast(0); return "%02d:%02d:%02d".format(total / 3600, total % 3600 / 60, total % 60) }
private fun formatSigned(ms: Long): String = (if (ms >= 0) "+" else "−") + "%.1fs".format(abs(ms) / 1000.0)
