package com.cinemasub.app

import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.cinemasub.app.data.SubtitleColor
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** Player: Steuerung, Lesen, Sync, Darstellung, Tempo, Gesperrt, Fehler. */
class PlayerScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    private fun showReady() {
        seed()
        showPlayer(ScreenshotFixtures.RESUME_ID)
        settle { exists(labelled(Sel.SYNC_CHIP)) }
    }

    @Test
    fun playerControls() {
        showReady()
        capture("player-steuerung")
    }

    @Test
    fun playerReading() {
        showReady()
        advance(5_000) // Steuerung blendet sich nach 4 s aus
        capture("player-lesen")
    }

    @Test
    fun playerSync() {
        showReady()
        rule.onNode(labelled(Sel.SYNC_CHIP)).performClick()
        settle { exists(hasText(Sel.SYNC_PANEL)) }
        advance(1_000)
        capture("player-sync")
    }

    /** Tab „Darstellung“; vorher eine abweichende Farbe, damit Vorschau und Untertitel darüber sichtbar mitziehen. */
    @Test
    fun playerAppearance() {
        repo.settings.update { it.copy(subtitleColor = SubtitleColor.YELLOW) }
        showReady()
        rule.onNode(labelled(Sel.SYNC_CHIP)).performClick()
        settle { exists(hasText(Sel.SYNC_PANEL)) }
        rule.onNode(hasText(Sel.APPEARANCE_TAB)).performClick()
        settle { exists(hasText(Sel.APPEARANCE_RESET)) }
        advance(1_000)
        capture("player-darstellung")
    }

    @Test
    fun playerSpeed() {
        showReady()
        rule.onNode(labelled(Sel.SPEED_CHIP)).performClick()
        settle { exists(hasText(Sel.SPEED_PANEL)) }
        advance(1_000)
        capture("player-tempo")
    }

    @Test
    fun playerLocked() {
        showReady()
        rule.onNode(labelled(Sel.LOCK_CHIP)).performClick()
        advance(600)
        rule.onRoot().performTouchInput { click(center) } // Tippen zeigt den Entsperr-Hinweis
        settle { exists(hasText(Sel.LOCKED_HINT, substring = true)) }
        capture("player-gesperrt")
    }

    @Test
    fun playerError() {
        // Eintrag existiert, die Datei dahinter nicht: "nicht lesbare Datei"
        runBlocking { db.subtitleFileDao().insert(ScreenshotFixtures.files.first { it.id == Sel.ERROR_FILE_ID }) }
        showPlayer(Sel.ERROR_FILE_ID)
        settle { exists(hasText(Sel.PLAYER_ERROR, substring = true)) }
        capture("player-fehler")
    }
}
