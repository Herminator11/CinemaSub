package com.cinemasub.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.BuildConfig
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.data.SwipeSensitivity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsState()
    val storage by vm.storage.collectAsState()
    val busy by vm.busy.collectAsState()
    val notice by vm.notice.collectAsState()
    val resolver = LocalContext.current.contentResolver
    BackHandler(onBack = onBack)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let { vm.export(resolver, it) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.import(resolver, it) }
    }
    var confirmImport by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.cinemaBackground(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("EINSTELLUNGEN", fontFamily = AppTheme.Display, fontSize = 28.sp, letterSpacing = 2.sp) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Zurück") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent, titleContentColor = AppTheme.Accent, navigationIconContentColor = AppTheme.TextPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Section("NEUE TITEL") {
                Label("Schriftgröße  ${s.defaultFontSize}")
                Slider(
                    value = s.defaultFontSize.toFloat(), onValueChange = { v -> vm.update { it.copy(defaultFontSize = v.toInt() / 4 * 4) } },
                    valueRange = 24f..80f, steps = 13, colors = sliderColors(),
                )
                Label("Kino-Helligkeit  ${s.defaultBrightness} %")
                Slider(
                    value = s.defaultBrightness.toFloat(), onValueChange = { v -> vm.update { it.copy(defaultBrightness = v.toInt()) } },
                    valueRange = 1f..100f, colors = sliderColors(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label("Bildschirm bleibt an", Modifier.weight(1f))
                    Switch(
                        checked = s.keepScreenOn, onCheckedChange = { v -> vm.update { it.copy(keepScreenOn = v) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = AppTheme.DarkBg, checkedTrackColor = AppTheme.Accent),
                    )
                }
                Hint("Gilt für neu hinzugefügte Titel. Bereits vorhandene behalten ihre eigenen Werte.")
            }

            Section("UNTERTITEL-AUSSEHEN") {
                // Vorschau auf schwarzem Grund wie im Saal
                Box(
                    Modifier.fillMaxWidth().heightIn(min = if (s.subtitlePosition == SubtitlePosition.CENTER) 120.dp else 140.dp)
                        .background(Color.Black, RoundedCornerShape(12.dp)).padding(12.dp),
                    contentAlignment = when (s.subtitlePosition) {
                        SubtitlePosition.TOP -> Alignment.TopCenter
                        SubtitlePosition.CENTER -> Alignment.Center
                        SubtitlePosition.BOTTOM -> Alignment.BottomCenter
                    },
                ) { SubtitleText("Ich habe das schon einmal gesehen.\nDu auch?", s, s.defaultFontSize.coerceAtMost(36).toFloat()) }
                Label("Schriftart")
                Chips(SubtitleFont.entries.toList(), s.subtitleFont, { it.label }) { v -> vm.update { it.copy(subtitleFont = v) } }
                Label("Farbe")
                Chips(SubtitleColor.entries.toList(), s.subtitleColor, { it.label }, swatch = { Color(it.argb) }) { v -> vm.update { it.copy(subtitleColor = v) } }
                Label("Stärke")
                Chips(SubtitleWeight.entries.toList(), s.subtitleWeight, { it.label }) { v -> vm.update { it.copy(subtitleWeight = v) } }
                Label("Rand")
                Chips(SubtitleOutline.entries.toList(), s.subtitleOutline, { it.label }) { v -> vm.update { it.copy(subtitleOutline = v) } }
                Label("Position")
                Chips(SubtitlePosition.entries.toList(), s.subtitlePosition, { it.label }) { v -> vm.update { it.copy(subtitlePosition = v) } }
                Hint("Tipp: „Gedimmt“ blendet im dunklen Saal weniger. Die Schriftgröße stellst du pro Titel im Sync-Panel ein.")
            }

            Section("BEDIENUNG IM KINO") {
                Label("Sprungwert (Doppeltippen, Tasten, Wischen)")
                Chips(AppSettings.SKIP_OPTIONS, s.skipSeconds, { "$it s" }) { v -> vm.update { it.copy(skipSeconds = v) } }
                Label("Tempo beim Gedrückthalten")
                Chips(AppSettings.BOOST_OPTIONS, s.boostSpeed, ::formatSpeed) { v -> vm.update { it.copy(boostSpeed = v) } }
                Label("Wisch-Empfindlichkeit")
                Chips(SwipeSensitivity.entries.toList(), s.swipeSensitivity, { it.label }) { v -> vm.update { it.copy(swipeSensitivity = v) } }
                Hint("Je höher die Empfindlichkeit, desto kürzer muss der Wisch zum Spulen sein.")
            }

            Section("UNTERTITEL-SUCHE") {
                Label("Standardsprache")
                Chips(Languages.all.map { it.first }, s.searchLanguage, { "${Languages.flag(it)}  ${Languages.all.first { l -> l.first == it }.second}" }) { v ->
                    vm.update { it.copy(searchLanguage = v) }
                }
            }

            Section("SERIEN") {
                Label("Sprache der Folgentitel")
                Chips(listOf("de", "en"), s.episodeTitleLanguage, { if (it == "de") "🇩🇪  Deutsch" else "🇬🇧  Englisch" }) { v -> vm.setEpisodeLanguage(v) }
                Hint("Folgentitel kommen von TMDB. Fehlt eine deutsche Übersetzung, steht der englische Titel da. Ein Wechsel lädt alle Titel neu.")
            }

            Section("SICHERUNG") {
                Hint("Speichert alle Titel mit Position, Sync und Einstellungen samt Untertiteldateien in einer ZIP-Datei – etwa für einen Handywechsel.")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        shape = MaterialTheme.shapes.small,
                        onClick = { exportLauncher.launch("cinemasub-sicherung-${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.zip") },
                        enabled = !busy, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AppTheme.Accent, contentColor = AppTheme.DarkBg),
                    ) { Text("Sichern") }
                    OutlinedButton(shape = MaterialTheme.shapes.small, onClick = { confirmImport = true }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Wiederherstellen") }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = AppTheme.Accent)
            }

            Section("SPEICHER") {
                val st = storage
                if (st == null) Hint("Wird berechnet …") else {
                    Label("${st.files} heruntergeladene Datei(en) · ${formatBytes(st.bytes)}")
                    if (st.orphanFiles > 0) {
                        Hint("${st.orphanFiles} davon gehören zu keinem Titel mehr (${formatBytes(st.orphanBytes)}).")
                        OutlinedButton(shape = MaterialTheme.shapes.small, onClick = vm::cleanup) { Text("Aufräumen") }
                    } else Hint("Nichts aufzuräumen.")
                }
            }

            Section("ÜBER") {
                Label("CinemaSub ${BuildConfig.VERSION_NAME}")
                Hint("Der Videoplayer basiert auf NextPlayer (GPL-3.0). Der Quellcode von NextPlayer steht unter github.com/anilbeesetti/nextplayer.")
                Hint("Titeldaten und Poster: TMDB. Dieses Produkt nutzt die TMDB-API, wird aber von TMDB weder unterstützt noch zertifiziert.")
                Hint("Untertitel: SubDL.")
            }
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            containerColor = AppTheme.DarkSurface,
            title = { Text("Sicherung wiederherstellen?", fontFamily = AppTheme.Display, fontSize = 24.sp, color = AppTheme.TextPrimary) },
            text = {
                Text(
                    "Neue Titel werden hinzugefügt. Vorhandene werden nur überschrieben, wenn die Sicherung sie später genutzt hat. " +
                        "Auch die Einstellungen werden aus der Sicherung übernommen.",
                    fontFamily = AppTheme.Body, color = AppTheme.TextSecondary,
                )
            },
            confirmButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = { confirmImport = false; importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }) { Text("Datei wählen") } },
            dismissButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = { confirmImport = false }) { Text("Abbrechen") } },
        )
    }
    notice?.let { n ->
        AlertDialog(
            onDismissRequest = vm::noticeShown,
            containerColor = AppTheme.DarkSurface,
            title = { Text(n.title, fontFamily = AppTheme.Display, fontSize = 24.sp, color = AppTheme.TextPrimary) },
            text = { Text(n.text, fontFamily = AppTheme.Body, color = AppTheme.TextSecondary) },
            confirmButton = { TextButton(shape = MaterialTheme.shapes.small, onClick = vm::noticeShown) { Text("OK") } },
        )
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(thumbColor = AppTheme.Accent, activeTrackColor = AppTheme.Accent, inactiveTrackColor = AppTheme.DarkSurface2)

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(AppTheme.DarkSurface, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontFamily = AppTheme.Display, fontSize = 22.sp, letterSpacing = 1.sp, color = AppTheme.Accent)
        content()
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, fontFamily = AppTheme.Body, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = AppTheme.TextPrimary)

@Composable
private fun Hint(text: String) = Text(text, fontFamily = AppTheme.Body, fontSize = 13.sp, color = AppTheme.TextSecondary)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Chips(options: List<T>, selected: T, label: (T) -> String, swatch: ((T) -> Color)? = null, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected, onClick = { onSelect(o) },
                label = { Text(label(o), fontFamily = AppTheme.Body, fontWeight = FontWeight.Medium) },
                leadingIcon = swatch?.let { sw -> { Box(Modifier.size(14.dp).clip(CircleShape).background(sw(o))) } },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = AppTheme.DarkSurface2, labelColor = AppTheme.TextSecondary,
                    selectedContainerColor = AppTheme.Accent, selectedLabelColor = AppTheme.DarkBg,
                ),
                border = null,
            )
        }
    }
}

private fun formatBytes(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "${b / 1024} KB"
    else -> "%.1f MB".format(b / 1024.0 / 1024.0)
}
