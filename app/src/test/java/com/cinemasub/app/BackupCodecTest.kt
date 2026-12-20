package com.cinemasub.app

import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.BackupCodec
import com.cinemasub.app.data.BackupEntry
import com.cinemasub.app.data.MergeAction
import com.cinemasub.app.data.SubtitleBackdrop
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.data.SwipeSensitivity
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {
    private fun file(id: String = "abc-123", used: Long? = 100) = SubtitleFile(
        id = id, name = "Inception.2010.srt", uri = "file:///x/$id.srt", language = "en", offsetMs = -1500, lastPositionMs = 42_000,
        playbackSpeed = 1.25f, fontSizePx = 52, brightnessPercent = 30, keepScreenOn = false, createdAt = 5, lastUsedAt = used,
        tmdbId = 27205, mediaTitle = "Inception", mediaType = "movie", releaseYear = "2010", posterPath = "/p.jpg", posterChecked = true,
        episodeTitle = "Pilot", episodeTitleChecked = true,
    )

    @Test fun roundTripKeepsEveryField() {
        val settings = AppSettings(defaultFontSize = 60, skipSeconds = 10, boostSpeed = 3f, swipeSensitivity = SwipeSensitivity.HIGH, searchLanguage = "de",
            subtitleFont = SubtitleFont.SERIF, subtitleColor = SubtitleColor.DIM, subtitleWeight = SubtitleWeight.BOLD,
            subtitleOutline = SubtitleOutline.OUTLINE, subtitlePosition = SubtitlePosition.BOTTOM, subtitleBackdrop = SubtitleBackdrop.P85)
        val json = BackupCodec.encode(listOf(BackupEntry(file(), "subtitles/abc-123.srt")), settings, 999)
        val data = BackupCodec.decode(json)
        assertEquals(1, data.entries.size)
        assertEquals(file(), data.entries[0].file)
        assertEquals("subtitles/abc-123.srt", data.entries[0].contentName)
        assertEquals(settings, data.settings)
        assertEquals(999, data.exportedAt)
    }

    @Test fun nullsSurviveTheRoundTrip() {
        val f = file().copy(episodeTitle = null, language = null, brightnessPercent = null, lastUsedAt = null, tmdbId = null, mediaTitle = null, mediaType = null, releaseYear = null, posterPath = null)
        val data = BackupCodec.decode(BackupCodec.encode(listOf(BackupEntry(f, null)), AppSettings(), 1))
        assertEquals(f, data.entries[0].file)
        assertNull(data.entries[0].contentName)
    }

    @Test fun rejectsForeignAndNewerFiles() {
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("""{"app":"Other","version":1}""") }
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("""{"app":"CinemaSub","version":99}""") }
    }

    @Test fun dropsEntriesWithUnsafeIdsAndClampsValues() {
        val json = JSONObject()
            .put("app", "CinemaSub").put("version", 1)
            .put("files", org.json.JSONArray()
                .put(JSONObject().put("id", "../evil").put("name", "x"))
                .put(JSONObject().put("id", "ok-1").put("name", "x").put("fontSizePx", 999).put("offsetMs", 99_999_999L).put("posterPath", "http://evil")))
            .toString()
        val data = BackupCodec.decode(json)
        assertEquals(listOf("ok-1"), data.entries.map { it.file.id })
        assertEquals(80, data.entries[0].file.fontSizePx)
        assertEquals(3_600_000L, data.entries[0].file.offsetMs)
        assertNull(data.entries[0].file.posterPath)
    }

    @Test fun mergeRules() {
        assertEquals(MergeAction.ADD, BackupCodec.decide(null, file()))
        assertEquals(MergeAction.UPDATE, BackupCodec.decide(file(used = 100), file(used = 200)))
        assertEquals(MergeAction.SKIP, BackupCodec.decide(file(used = 200), file(used = 100)))
        assertEquals(MergeAction.SKIP, BackupCodec.decide(file(used = null), file(used = null)))
    }

    @Test fun settingsFallBackOnInvalidValues() {
        val s = AppSettings.fromJson(JSONObject().put("skipSeconds", 7).put("boostSpeed", 9.0).put("searchLanguage", "xx").put("defaultBrightness", 500))
        assertEquals(5, s.skipSeconds); assertEquals(2f, s.boostSpeed); assertEquals("en", s.searchLanguage); assertEquals(100, s.defaultBrightness)
        assertEquals(AppSettings(), AppSettings.fromJson(null))
        assertEquals(SubtitleColor.WHITE, AppSettings.fromJson(JSONObject().put("subtitleColor", "PINK")).subtitleColor)
    }

    // --- Phase 6: Hintergrund hinter dem Untertitel und E3 (Wiederherstellen überschreibt nichts, was fehlt) ---

    /** Aktueller Stand auf dem Gerät, der beim Wiederherstellen als Rückfall dient. */
    private val current = AppSettings(defaultFontSize = 56, skipSeconds = 30, subtitleColor = SubtitleColor.YELLOW, subtitleBackdrop = SubtitleBackdrop.P35)

    /** `library.json`, wie sie die App vor Phase 6 geschrieben hat (ohne `subtitleBackdrop`). */
    private val oldLibraryJson = """
        {
          "app": "CinemaSub", "version": 1, "exportedAt": 1734600000000,
          "settings": {
            "defaultFontSize": 48, "defaultBrightness": 20, "keepScreenOn": false, "skipSeconds": 10, "boostSpeed": 3,
            "swipeSensitivity": "LOW", "searchLanguage": "de", "episodeTitleLanguage": "en",
            "subtitleFont": "BARLOW", "subtitleColor": "DIM", "subtitleWeight": "BOLD",
            "subtitleOutline": "OUTLINE", "subtitlePosition": "BOTTOM"
          },
          "files": [
            {
              "id": "abc-123", "name": "Inception.2010.srt", "uri": "file:///x/abc-123.srt", "language": "en",
              "offsetMs": -1500, "lastPositionMs": 42000, "playbackSpeed": 1.25, "fontSizePx": 52,
              "brightnessPercent": 30, "keepScreenOn": false, "createdAt": 5, "lastUsedAt": 100,
              "tmdbId": 27205, "mediaTitle": "Inception", "mediaType": "movie", "releaseYear": "2010",
              "posterPath": "/p.jpg", "posterChecked": true, "episodeTitle": "Pilot", "episodeTitleChecked": true,
              "contentName": "subtitles/abc-123.srt"
            }
          ]
        }
    """.trimIndent()

    @Test fun backdropMissingKeepsBaseOrDefault() {
        val o = AppSettings().toJson().apply { remove("subtitleBackdrop") }
        assertEquals(SubtitleBackdrop.OFF, AppSettings.fromJson(o).subtitleBackdrop)
        assertEquals(SubtitleBackdrop.P35, AppSettings.fromJson(o, current).subtitleBackdrop)
    }

    @Test fun backdropSurvivesRoundTrip() {
        SubtitleBackdrop.entries.forEach { b ->
            val data = BackupCodec.decode(BackupCodec.encode(emptyList(), AppSettings(subtitleBackdrop = b), 1), current)
            assertEquals(b, data.settings!!.subtitleBackdrop)
        }
    }

    @Test fun invalidBackdropFallsBackToBase() {
        val o = JSONObject().put("subtitleBackdrop", "P99")
        assertEquals(SubtitleBackdrop.OFF, AppSettings.fromJson(o).subtitleBackdrop)
        assertEquals(SubtitleBackdrop.P35, AppSettings.fromJson(o, current).subtitleBackdrop)
        assertEquals(SubtitleBackdrop.P35, AppSettings.fromJson(JSONObject().put("subtitleBackdrop", 55), current).subtitleBackdrop)
    }

    @Test fun completeOldLibraryJsonImports() {
        val data = BackupCodec.decode(oldLibraryJson, current)
        assertEquals(1, data.version)
        assertEquals(listOf(file()), data.entries.map { it.file })
        assertEquals("subtitles/abc-123.srt", data.entries[0].contentName)
        val expected = AppSettings(
            defaultFontSize = 48, defaultBrightness = 20, keepScreenOn = false, skipSeconds = 10, boostSpeed = 3f,
            swipeSensitivity = SwipeSensitivity.LOW, searchLanguage = "de", episodeTitleLanguage = "en",
            subtitleFont = SubtitleFont.BARLOW, subtitleColor = SubtitleColor.DIM, subtitleWeight = SubtitleWeight.BOLD,
            subtitleOutline = SubtitleOutline.OUTLINE, subtitlePosition = SubtitlePosition.BOTTOM,
            subtitleBackdrop = SubtitleBackdrop.P35, // fehlt in der alten Sicherung → aktueller Wert bleibt (E3)
        )
        assertEquals(expected, data.settings)
        // Ohne aktuellen Stand (z. B. frische Installation) kommt für das neue Feld der Standard heraus.
        assertEquals(SubtitleBackdrop.OFF, BackupCodec.decode(oldLibraryJson).settings!!.subtitleBackdrop)
    }

    @Test fun backupWithoutSettingsBlockLeavesSettingsAlone() {
        val json = JSONObject(oldLibraryJson).apply { remove("settings") }.toString()
        val data = BackupCodec.decode(json, current)
        assertNull(data.settings)
        assertEquals(1, data.entries.size)
        // Kein Objekt unter "settings" (z. B. null) zählt ebenfalls als fehlend.
        assertNull(BackupCodec.decode(JSONObject(oldLibraryJson).put("settings", JSONObject.NULL).toString(), current).settings)
    }

    @Test fun missingSingleKeysKeepCurrentValues() {
        val partial = JSONObject().put("subtitleFont", "MONO").put("skipSeconds", 7) // 7 ist ungültig
        val root = JSONObject().put("app", "CinemaSub").put("version", 1).put("settings", partial)
        val restored = BackupCodec.decode(root.toString(), current).settings
        assertNotNull(restored)
        assertEquals(current.copy(subtitleFont = SubtitleFont.MONO), restored)
    }

    @Test fun defaultAppearanceResetsExactlyTheSixAppearanceValues() {
        val custom = AppSettings(
            defaultFontSize = 72, defaultBrightness = 40, keepScreenOn = false, skipSeconds = 30, boostSpeed = 4f,
            swipeSensitivity = SwipeSensitivity.HIGH, searchLanguage = "de", episodeTitleLanguage = "en",
            subtitleFont = SubtitleFont.MONO, subtitleColor = SubtitleColor.CYAN, subtitleWeight = SubtitleWeight.BOLD,
            subtitleOutline = SubtitleOutline.NONE, subtitlePosition = SubtitlePosition.TOP, subtitleBackdrop = SubtitleBackdrop.P85,
        )
        val d = AppSettings()
        val expected = custom.copy(
            subtitleFont = d.subtitleFont, subtitleColor = d.subtitleColor, subtitleWeight = d.subtitleWeight,
            subtitleOutline = d.subtitleOutline, subtitlePosition = d.subtitlePosition, subtitleBackdrop = d.subtitleBackdrop,
        )
        assertEquals(expected, custom.withDefaultAppearance())
    }
}
