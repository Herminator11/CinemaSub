package com.cinemasub.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleBackdrop
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.ui.SubtitleText
import com.cinemasub.app.ui.theme.PlayerColors

/** Höhe der Vorschau; fest, damit die Auswahl darunter beim Umschalten der Position nicht springt (S-F6). */
private val PreviewHeight = 140.dp
private const val PREVIEW_MAX_SIZE = 36

/**
 * Darstellung des Untertitels: Vorschau und Auswahl. Zustandslos (State + Callback),
 * damit Phase 6 sie leicht zum gemeinsamen `AppearancePicker` herauslösen kann.
 */
@Composable
internal fun AppearanceSection(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Section(stringResource(R.string.settings_section_appearance)) {
        AppearancePreview(settings)
        Label(stringResource(R.string.settings_font))
        Choice(SubtitleFont.entries.toList(), settings.subtitleFont, { it.label }) { v -> onChange { it.copy(subtitleFont = v) } }
        Label(stringResource(R.string.settings_color))
        ChoiceChips(SubtitleColor.entries.toList(), settings.subtitleColor, { it.label }, swatch = { Color(it.argb) }) { v -> onChange { it.copy(subtitleColor = v) } }
        Label(stringResource(R.string.settings_weight))
        Choice(SubtitleWeight.entries.toList(), settings.subtitleWeight, { it.label }) { v -> onChange { it.copy(subtitleWeight = v) } }
        Label(stringResource(R.string.settings_outline))
        Choice(SubtitleOutline.entries.toList(), settings.subtitleOutline, { it.label }) { v -> onChange { it.copy(subtitleOutline = v) } }
        Label(stringResource(R.string.settings_position))
        Choice(SubtitlePosition.entries.toList(), settings.subtitlePosition, { it.label }) { v -> onChange { it.copy(subtitlePosition = v) } }
        Label(stringResource(R.string.settings_backdrop))
        Choice(SubtitleBackdrop.entries.toList(), settings.subtitleBackdrop, { it.label }) { v -> onChange { it.copy(subtitleBackdrop = v) } }
        Hint(stringResource(R.string.settings_appearance_hint))
    }
}

/** Vorschau auf schwarzem Grund wie im Saal. */
@Composable
private fun AppearancePreview(settings: AppSettings) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = PreviewHeight)
            .background(PlayerColors.screen, MaterialTheme.shapes.small).padding(12.dp),
        contentAlignment = when (settings.subtitlePosition) {
            SubtitlePosition.TOP -> Alignment.TopCenter
            SubtitlePosition.CENTER -> Alignment.Center
            SubtitlePosition.BOTTOM -> Alignment.BottomCenter
        },
    ) { SubtitleText(stringResource(R.string.settings_preview_text), settings, settings.defaultFontSize.coerceAtMost(PREVIEW_MAX_SIZE).toFloat()) }
}
