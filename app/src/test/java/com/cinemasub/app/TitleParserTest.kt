package com.cinemasub.app

import com.cinemasub.app.data.TitleParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleParserTest {
    @Test fun releaseNameWithYear() {
        val p = TitleParser.parse("My.Neighbor.Totoro.1988.1080p.BluRay.x264.en.srt")
        assertEquals("My Neighbor Totoro", p.title)
        assertEquals(1988, p.year)
        assertFalse(p.isSeries)
    }

    @Test fun seriesEpisode() {
        val p = TitleParser.parse("Breaking.Bad.S02E05.720p.HDTV.srt")
        assertEquals("Breaking Bad", p.title)
        assertTrue(p.isSeries)
    }

    @Test fun underscoresAndLanguageWords() {
        val p = TitleParser.parse("Totoro_English_Subtitles_Kino.srt")
        assertEquals("Totoro", p.title)
    }

    @Test fun parenthesisedYearAndTrailingLanguage() {
        val p = TitleParser.parse("Blade Runner 2049 (2017) de.srt")
        assertEquals("Blade Runner 2049", p.title)
        assertEquals(2017, p.year)
    }

    @Test fun plainName() {
        val p = TitleParser.parse("Inception.srt")
        assertEquals("Inception", p.title)
        assertEquals(null, p.year)
    }
}
