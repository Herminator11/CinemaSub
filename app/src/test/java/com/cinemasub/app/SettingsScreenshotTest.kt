package com.cinemasub.app

import androidx.compose.ui.test.hasText
import org.junit.Test

/** Einstellungen: Anfang und der Darstellungsblock mit dem gemeinsamen AppearancePicker. */
class SettingsScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    @Test
    fun settings() {
        showSettings()
        settle { exists(hasText(Sel.SETTINGS_TITLE)) }
        capture("einstellungen")
    }

    @Test
    fun settingsAppearance() {
        showSettings()
        settle { exists(hasText(Sel.SETTINGS_TITLE)) }
        // Hochformat: weit genug, dass der Zurücksetzen-Knopf zu sehen ist; quer: Abschnittstitel oben
        val limit = if (landscape) 0.3f else 0.15f
        swipeUpUntil { relativeTop(hasText(Sel.SETTINGS_APPEARANCE)) < limit }
        capture("einstellungen-darstellung")
    }
}
