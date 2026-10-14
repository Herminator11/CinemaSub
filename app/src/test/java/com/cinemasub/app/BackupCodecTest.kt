package com.cinemasub.app

import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.BackupCodec
import com.cinemasub.app.data.BackupEntry
import com.cinemasub.app.data.MergeAction
import com.cinemasub.app.data.SubtitleFile
import com.cinemasub.app.data.SubtitleColor
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.data.SubtitleWeight
import com.cinemasub.app.data.SwipeSensitivity
import org.json.JSONObject
import org.junit.Assert.assertEquals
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
            subtitleOutline = SubtitleOutline.OUTLINE, subtitlePosition = SubtitlePosition.BOTTOM)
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
}
