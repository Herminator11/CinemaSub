package com.cinemasub.app

import android.content.Context
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleBackdrop
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.data.SwipeSensitivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** `resetAppearance()` setzt genau die sechs Darstellungswerte zurück, speichert dauerhaft und lässt alles andere stehen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class SettingsRepositoryTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test fun resetAppearanceTouchesOnlyAppearance() {
        val custom = AppSettings(
            defaultFontSize = 72, defaultBrightness = 40, keepScreenOn = false, skipSeconds = 30, boostSpeed = 4f,
            swipeSensitivity = SwipeSensitivity.HIGH, searchLanguage = "de", episodeTitleLanguage = "en",
            subtitleFont = SubtitleFont.MONO, subtitleColor = SubtitleColor.CYAN, subtitleWeight = SubtitleWeight.BOLD,
            subtitleOutline = SubtitleOutline.NONE, subtitlePosition = SubtitlePosition.TOP, subtitleBackdrop = SubtitleBackdrop.P85,
        )
        val repo = SettingsRepository(context)
        repo.update { custom }

        repo.resetAppearance()

        val d = AppSettings()
        val expected = custom.copy(
            subtitleFont = d.subtitleFont, subtitleColor = d.subtitleColor, subtitleWeight = d.subtitleWeight,
            subtitleOutline = d.subtitleOutline, subtitlePosition = d.subtitlePosition, subtitleBackdrop = d.subtitleBackdrop,
        )
        assertEquals(expected, repo.settings.value)
        // Gespeichert, nicht nur im Speicher: ein neues Repository liest denselben Stand.
        assertEquals(expected, SettingsRepository(context).settings.value)
    }
}
