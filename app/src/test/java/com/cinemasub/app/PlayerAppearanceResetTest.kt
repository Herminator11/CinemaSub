package com.cinemasub.app

import android.content.Context
import androidx.room.Room
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.data.appearance
import com.cinemasub.app.ui.player.PlayerViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Darstellung im Player: Änderungen gehen in die globalen Einstellungen; Zurücksetzen setzt auch die Titelgröße (E2). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class PlayerAppearanceResetTest {
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var vm: PlayerViewModel

    private val custom = SubtitleAppearance(
        SubtitleFont.MONO, SubtitleColor.YELLOW, SubtitleWeight.BOLD, SubtitleOutline.OUTLINE, SubtitlePosition.TOP,
    )

    @Before fun setUp() {
        val context: Context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        vm = PlayerViewModel(SubtitleRepository(context, db.subtitleFileDao(), settings), "egal")
    }

    @After fun tearDown() = db.close()

    @Test fun setAppearanceWritesGlobalSettings() {
        settings.update { it.copy(defaultFontSize = 56) }
        vm.setAppearance(custom)
        assertEquals(custom, settings.settings.value.appearance)
        assertEquals(56, settings.settings.value.defaultFontSize)
    }

    @Test fun resetRestoresAppearanceAndTitleSize() {
        settings.update { it.copy(defaultFontSize = 56) }
        vm.setAppearance(custom)
        vm.setFontSize(72)

        vm.resetAppearance()

        assertEquals(SubtitleAppearance.DEFAULT, settings.settings.value.appearance)
        assertEquals(56, vm.fontSize.value)
        // Die Vorgabe für neue Titel selbst bleibt unangetastet
        assertEquals(56, settings.settings.value.defaultFontSize)
    }
}
