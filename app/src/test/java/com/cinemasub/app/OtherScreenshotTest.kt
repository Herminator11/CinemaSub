package com.cinemasub.app

import androidx.compose.ui.test.hasText
import org.junit.Test

/** Suche (Ausgangszustand) und Einstellungen. */
class OtherScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    @Test
    fun find() {
        requireApiKeys()
        showFind()
        settle { exists(hasText(Sel.SEARCH_TITLE)) }
        capture("suche-start")
    }

    @Test
    fun settings() {
        showSettings()
        settle { exists(hasText(Sel.SETTINGS_TITLE)) }
        capture("einstellungen")
    }
}
