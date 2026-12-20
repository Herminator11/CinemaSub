package com.cinemasub.app

import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.data.SwipeSensitivity
import com.cinemasub.app.data.appearance
import com.cinemasub.app.data.withAppearance
import org.junit.Assert.assertEquals
import org.junit.Test

/** Abbildung zwischen [AppSettings] und [SubtitleAppearance]: genau die fünf Darstellungswerte, sonst nichts. */
class SubtitleAppearanceTest {
    private val custom = SubtitleAppearance(
        SubtitleFont.SERIF, SubtitleColor.YELLOW, SubtitleWeight.BOLD, SubtitleOutline.OUTLINE, SubtitlePosition.BOTTOM,
    )
    private val other = AppSettings(
        defaultFontSize = 64, defaultBrightness = 30, keepScreenOn = false, skipSeconds = 10, boostSpeed = 3f,
        swipeSensitivity = SwipeSensitivity.LOW, searchLanguage = "de", episodeTitleLanguage = "en",
    )

    @Test fun appearanceReadsTheFiveFields() {
        val s = other.copy(
            subtitleFont = SubtitleFont.SERIF, subtitleColor = SubtitleColor.YELLOW, subtitleWeight = SubtitleWeight.BOLD,
            subtitleOutline = SubtitleOutline.OUTLINE, subtitlePosition = SubtitlePosition.BOTTOM,
        )
        assertEquals(custom, s.appearance)
    }

    @Test fun withAppearanceKeepsEverythingElse() {
        val s = other.withAppearance(custom)
        assertEquals(custom, s.appearance)
        assertEquals(other, s.withAppearance(other.appearance))
    }

    @Test fun defaultMatchesAppSettingsDefaults() {
        assertEquals(AppSettings().appearance, SubtitleAppearance.DEFAULT)
        assertEquals(other, other.withAppearance(custom).withDefaultAppearance())
    }
}
