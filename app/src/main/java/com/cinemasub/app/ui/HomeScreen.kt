package com.cinemasub.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SubtitleFile
import dev.anilbeesetti.nextplayer.feature.player.PlayerActivity
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel, onOpen: (String) -> Unit) {
    val files by vm.files.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.messageShown() }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TopAppBar(title = { Text("CinemaSub") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                Text("+  Untertiteldatei hinzufügen")
            }
        },
    ) { padding ->
        if (files.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Noch keine Untertitel.\nFüge eine .srt-Datei hinzu und lies im Kino mit.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(files, key = { it.id }) { f ->
                    FileCard(f, onOpen = { onOpen(f.id) }, onPlayVideo = { videoFor = f; videoPicker.launch(arrayOf("video/*")) }, onDelete = { vm.delete(f) }, onLanguage = { vm.setLanguage(f, it) })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileCard(f: SubtitleFile, onOpen: () -> Unit, onPlayVideo: () -> Unit, onDelete: () -> Unit, onLanguage: (String?) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onOpen, onLongClick = { menu = true }),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Languages.flag(f.language), fontSize = 30.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                val used = f.lastUsedAt?.let { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) } ?: "noch nie"
                Text(
                    "Zuletzt: $used · Offset ${formatOffset(f.offsetMs)} · Position ${formatClock(f.lastPositionMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Mit Video abspielen") }, onClick = { onPlayVideo(); menu = false })
            HorizontalDivider()
            Languages.all.forEach { (code, label) ->
                DropdownMenuItem(
                    text = { Text("${Languages.flag(code)}  $label") },
                    onClick = { onLanguage(code); menu = false },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Aus Liste entfernen") }, onClick = { onDelete(); menu = false })
        }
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
