package com.cinemasub.app.ui.player

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.appearance
import com.cinemasub.app.ui.components.AppearancePicker
import com.cinemasub.app.ui.components.AppearancePickerDefaults

/**
 * Tab „Darstellung“ im Player-Sheet: derselbe [AppearancePicker] wie in den Einstellungen. Die Darstellung gilt
 * global und wirkt sofort auf den Untertitel über dem Sheet; die Schriftgröße ist die des Titels. Zurücksetzen
 * stellt zusätzlich die Titelgröße auf die Vorgabe für neue Titel (E2).
 */
@Composable
internal fun AppearanceTab(state: PlayerUiState, actions: PlayerActions, compact: Boolean) {
    val defaultSize = state.settings.defaultFontSize
    val appearance = state.settings.appearance
    AppearancePicker(
        appearance = appearance,
        fontSize = state.fontSize,
        onChange = actions.setAppearance,
        onReset = actions.resetAppearance,
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        onFontSize = actions.setFontSize,
        fontSizeRange = MIN_FONT..MAX_FONT,
        canReset = appearance != SubtitleAppearance.DEFAULT || state.fontSize != defaultSize,
        previewHeight = if (compact) AppearancePickerDefaults.PreviewHeightCompact else AppearancePickerDefaults.PreviewHeight,
    )
}
