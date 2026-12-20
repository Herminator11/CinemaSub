package com.cinemasub.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cinemasub.app.BuildConfig
import com.cinemasub.app.R
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SwipeSensitivity
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.ui.components.Choice
import com.cinemasub.app.ui.components.ChoiceChips
import com.cinemasub.app.ui.components.languageName
import com.cinemasub.app.ui.formatSpeed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FONT_SIZE_MIN = 24
private const val FONT_SIZE_MAX = 80
private const val FONT_SIZE_STEPS = 13 // 4er-Schritte von 24 bis 80
private const val BRIGHTNESS_MIN = 1
private const val BRIGHTNESS_MAX = 100

@Composable
internal fun NewTitlesSection(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Section(stringResource(R.string.settings_section_new_titles)) {
        SettingSlider(
            value = s.defaultFontSize, range = FONT_SIZE_MIN..FONT_SIZE_MAX, steps = FONT_SIZE_STEPS,
            label = { stringResource(R.string.settings_font_size, it) }, stateText = { stringResource(R.string.settings_font_size_state, it) },
            onFinished = { v -> onChange { it.copy(defaultFontSize = v) } },
        )
        SettingSlider(
            value = s.defaultBrightness, range = BRIGHTNESS_MIN..BRIGHTNESS_MAX, steps = 0,
            label = { stringResource(R.string.settings_brightness, it) }, stateText = { stringResource(R.string.settings_brightness_state, it) },
            onFinished = { v -> onChange { it.copy(defaultBrightness = v) } },
        )
        SwitchRow(stringResource(R.string.settings_keep_screen_on), s.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
        Hint(stringResource(R.string.settings_new_titles_hint))
    }
}

@Composable
internal fun ControlsSection(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Section(stringResource(R.string.settings_section_controls)) {
        Label(stringResource(R.string.settings_skip))
        Choice(AppSettings.SKIP_OPTIONS, s.skipSeconds, { stringResource(R.string.settings_skip_option, it) }) { v -> onChange { it.copy(skipSeconds = v) } }
        Label(stringResource(R.string.settings_boost))
        Choice(AppSettings.BOOST_OPTIONS, s.boostSpeed, { formatSpeed(it) }) { v -> onChange { it.copy(boostSpeed = v) } }
        Label(stringResource(R.string.settings_swipe))
        Choice(SwipeSensitivity.entries.toList(), s.swipeSensitivity, { it.label }) { v -> onChange { it.copy(swipeSensitivity = v) } }
        Hint(stringResource(R.string.settings_swipe_hint))
    }
}

@Composable
internal fun SearchLanguageSection(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Section(stringResource(R.string.settings_section_search)) {
        Label(stringResource(R.string.settings_search_language))
        ChoiceChips(Languages.all.map { it.first }, s.searchLanguage, { languageName(it) ?: it.uppercase() }, swatch = null) { v -> onChange { it.copy(searchLanguage = v) } }
    }
}

@Composable
internal fun SeriesSection(s: AppSettings, onEpisodeLanguage: (String) -> Unit) {
    Section(stringResource(R.string.settings_section_series)) {
        Label(stringResource(R.string.settings_episode_language))
        Choice(listOf("de", "en"), s.episodeTitleLanguage, { languageName(it) ?: it.uppercase() }, onEpisodeLanguage)
        Hint(stringResource(R.string.settings_episode_hint))
    }
}

@Composable
internal fun BackupSection(busy: Boolean, onBackup: (fileName: String) -> Unit, onRestore: () -> Unit) {
    val fileName = stringResource(R.string.settings_backup_file_name, SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    val running = stringResource(R.string.settings_backup_running)
    Section(stringResource(R.string.settings_section_backup)) {
        Hint(stringResource(R.string.settings_backup_hint))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(shape = MaterialTheme.shapes.small, onClick = { onBackup(fileName) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_backup))
            }
            OutlinedButton(shape = MaterialTheme.shapes.small, onClick = onRestore, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_restore))
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = running })
    }
}

@Composable
internal fun StorageSection(storage: SubtitleRepository.StorageInfo?, onCleanup: () -> Unit) {
    Section(stringResource(R.string.settings_section_storage)) {
        if (storage == null) Hint(stringResource(R.string.settings_storage_calculating)) else {
            Label(stringResource(R.string.settings_storage_summary, storage.files, formatBytes(storage.bytes)))
            if (storage.orphanFiles > 0) {
                Hint(stringResource(R.string.settings_storage_orphans, storage.orphanFiles, formatBytes(storage.orphanBytes)))
                OutlinedButton(shape = MaterialTheme.shapes.small, onClick = onCleanup) { Text(stringResource(R.string.settings_storage_clean)) }
            } else Hint(stringResource(R.string.settings_storage_nothing))
        }
    }
}

@Composable
internal fun AboutSection() {
    Section(stringResource(R.string.settings_section_about)) {
        Label(stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME))
        Hint(stringResource(R.string.settings_about_nextplayer))
        Hint(stringResource(R.string.settings_about_tmdb))
        Hint(stringResource(R.string.settings_about_subdl))
    }
}

@Composable
private fun formatBytes(b: Long): String = when {
    b < 1024 -> stringResource(R.string.settings_size_bytes, b)
    b < 1024 * 1024 -> stringResource(R.string.settings_size_kb, b / 1024)
    else -> stringResource(R.string.settings_size_mb, "%.1f".format(b / 1024.0 / 1024.0))
}
