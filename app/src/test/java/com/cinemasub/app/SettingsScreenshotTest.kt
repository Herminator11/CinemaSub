package com.cinemasub.app

import androidx.compose.ui.test.hasText
import org.junit.Test

/** Einstellungen. */
class SettingsScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    @Test
    fun settings() {
        showSettings()
        settle { exists(hasText(Sel.SETTINGS_TITLE)) }
        capture("einstellungen")
    }
}
