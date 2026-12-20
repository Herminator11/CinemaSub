package com.cinemasub.app

import android.content.Context
import androidx.room.Room
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.BackupCodec
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** E3 über den echten Importweg (ZIP → [SubtitleRepository.importBackup] → [SettingsRepository]). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class BackupImportSettingsTest {
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var repo: SubtitleRepository

    private val current = AppSettings(defaultFontSize = 56, skipSeconds = 30, subtitleColor = SubtitleColor.YELLOW)

    @Before fun setUp() {
        val context: Context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        settings.update { current }
        repo = SubtitleRepository(context, db.subtitleFileDao(), settings)
    }

    @After fun tearDown() = db.close()

    private fun zipOf(library: JSONObject): ByteArrayInputStream {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(BackupCodec.LIBRARY_NAME))
            zip.write(library.toString().toByteArray())
            zip.closeEntry()
        }
        return ByteArrayInputStream(out.toByteArray())
    }

    private fun library(settingsBlock: JSONObject?) = JSONObject(BackupCodec.encode(emptyList(), AppSettings(), 1)).apply {
        if (settingsBlock == null) remove("settings") else put("settings", settingsBlock)
    }

    @Test fun importWithoutSettingsBlockLeavesSettingsUnchanged() = runBlocking {
        repo.importBackup(zipOf(library(null)))
        assertEquals(current, settings.settings.value)
        // Auch nach dem Neuladen aus dem Speicher.
        assertEquals(current, SettingsRepository(RuntimeEnvironment.getApplication()).settings.value)
    }

    @Test fun importWithPartialSettingsKeepsMissingValues() = runBlocking {
        repo.importBackup(zipOf(library(JSONObject().put("subtitleFont", "MONO"))))
        assertEquals(current.copy(subtitleFont = SubtitleFont.MONO), settings.settings.value)
    }
}
