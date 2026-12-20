package com.cinemasub.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cinemasub.app.R
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.appearance
import com.cinemasub.app.data.withAppearance
import com.cinemasub.app.ui.components.AppearancePicker

/**
 * Darstellung des Untertitels über den gemeinsamen [AppearancePicker]. Die Vorschau zeigt die Vorgabe für neue
 * Titel (`defaultFontSize`); deren Regler bleibt unter „Neue Titel“. Zurücksetzen betrifft nur die Darstellung (E2).
 */
@Composable
internal fun AppearanceSection(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, onReset: () -> Unit) {
    Section(stringResource(R.string.settings_section_appearance)) {
        AppearancePicker(
            appearance = settings.appearance,
            fontSize = settings.defaultFontSize,
            onChange = { a -> onChange { it.withAppearance(a) } },
            onReset = onReset,
        )
        Hint(stringResource(R.string.settings_appearance_hint))
    }
}
