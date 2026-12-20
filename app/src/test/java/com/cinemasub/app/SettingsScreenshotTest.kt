package com.cinemasub.app

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.cinemasub.app.data.SubtitleBackdrop
import org.junit.Test

/** Einstellungen. */
class SettingsScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    @Test
    fun settings() {
        showSettings()
        settle { exists(hasText(Sel.SETTINGS_TITLE)) }
        capture("einstellungen")
    }

    /** Phase 6: Hintergrund 55 % gewählt; gescrollt bis zur neuen Zeile „Hintergrund“. */
    @Test
    fun settingsBackdrop() {
        repo.settings.update { it.copy(subtitleBackdrop = SubtitleBackdrop.P55) }
        showSettings()
        settle { exists(hasText(Sel.SETTINGS_TITLE)) }
        // performScrollTo hängt bei angehaltener Compose-Uhr (siehe ScreenshotHarness.scrollTo), deshalb per Wischen.
        val rootHeight = rule.onRoot().fetchSemanticsNode().boundsInRoot.bottom
        var tries = 0
        // boundsInRoot ist auf den sichtbaren Bereich beschnitten: außerhalb ist das Rechteck leer.
        fun chip() = rule.onNode(hasText(Sel.BACKDROP_CHIP)).fetchSemanticsNode().boundsInRoot
        while (chip().height == 0f || chip().bottom > rootHeight * 0.7f) {
            check(++tries <= 10) { "Hintergrund-Zeile nicht erreichbar" }
            rule.onNode(hasScrollAction()).performTouchInput { swipeUp(startY = bottom * 0.7f, endY = top + height * 0.4f, durationMillis = 200) }
            advance(800)
        }
        capture("einstellungen-hintergrund")
    }
}
