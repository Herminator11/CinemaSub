package com.cinemasub.app

import com.cinemasub.app.engine.SubtitleLookup
import com.cinemasub.app.engine.SynchronizationEngine
import com.cinemasub.app.data.Languages
import com.cinemasub.app.data.SubtitleEntry
import com.cinemasub.app.parser.SrtParser
import com.cinemasub.app.parser.SubtitleDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoreTest {
    private val srt = "﻿1\r\n00:02:37,324 --> 00:02:39,493\r\n<i>Dad, do you</i>\r\nwant candy?\r\n\r\n2\r\n00:02:39.576 --> 00:02:42,037\r\n{\\an8}Yes!\r\n"

    @Test fun parsesSrt() {
        val e = SrtParser.parse(srt)
        assertEquals(2, e.size)
        assertEquals(157_324L, e[0].startTimeMs)
        assertEquals("Dad, do you\nwant candy?", e[0].text)
        assertEquals("Yes!", e[1].text)
    }

    @Test fun lookupFindsActive() {
        val e = SrtParser.parse(srt)
        assertEquals(-1, SubtitleLookup.activeIndex(e, 100_000))
        assertEquals(0, SubtitleLookup.activeIndex(e, 158_000))
        assertEquals(-1, SubtitleLookup.activeIndex(e, 159_540))
        assertEquals(1, SubtitleLookup.activeIndex(e, 160_000))
    }

    @Test fun parsesBlocksSeparatedByWhitespaceOnlyLines() {
        val e = SrtParser.parse("1\n00:00:01,000 --> 00:00:02,000\nHello\n \t\n2\n00:00:05,000 --> 00:00:07,000\nWorld\n")
        assertEquals(listOf("Hello", "World"), e.map { it.text })
    }

    @Test fun lookupKeepsLongCueAfterManyShortOnes() {
        val long = SubtitleEntry(1, 0, 60_000, "long")
        val short = (1..12).map { SubtitleEntry(it + 1, it * 1000L, it * 1000L + 500, "s$it") }
        val e = listOf(long) + short
        val maxEnd = SubtitleLookup.prefixMaxEnd(e)
        assertEquals(0, SubtitleLookup.activeIndex(e, 12_800))
        assertEquals(0, SubtitleLookup.activeIndex(e, 12_800, maxEnd))
        assertEquals(12, SubtitleLookup.activeIndex(e, 12_200, maxEnd))
        assertEquals(-1, SubtitleLookup.activeIndex(e, 60_000, maxEnd))
    }

    @Test fun decodesUtf16Utf8AndWindows1252() {
        val text = "1\n00:00:01,000 --> 00:00:02,000\nGrüße\n"
        assertEquals(text, SubtitleDecoder.decode(byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + text.toByteArray(Charsets.UTF_16LE)))
        assertEquals(text, SubtitleDecoder.decode(byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + text.toByteArray(Charsets.UTF_16BE)))
        assertEquals(text, SubtitleDecoder.decode(text.toByteArray(Charsets.UTF_8)))
        assertEquals(text, SubtitleDecoder.decode(text.toByteArray(charset("windows-1252"))))
        assertEquals("a�b", SubtitleDecoder.decode("a�b".toByteArray(Charsets.UTF_8)))
    }

    @Test fun detectsLanguageFromWholeWordsOnly() {
        assertEquals("en", Languages.detect("Totoro_English_Subtitles_Kino.srt"))
        assertEquals("de", Languages.detect("Film.de.srt"))
        assertEquals("en", Languages.detect("Film.en.forced.srt"))
        assertNull(Languages.detect("Kiki-Delivery-Service.srt"))
        assertNull(Languages.detect("The_End.srt"))
        assertNull(Languages.detect("Casa.de.Papel.srt"))
        assertNull(Languages.detect("It.srt"))
    }

    @Test fun engineRunsIndependentlyAndKeepsTimeOnSpeedChange() {
        var now = 0L
        val en = SynchronizationEngine { now }
        en.play()
        now += 10_000_000_000
        assertEquals(10_000, en.filmTimeMs())
        en.setSpeed(2f)
        now += 5_000_000_000
        assertEquals(20_000, en.filmTimeMs())
        en.pause(); now += 9_000_000_000
        assertEquals(20_000, en.filmTimeMs())
        en.offsetMs = -2400
        assertEquals(17_600, en.effectiveTimeMs())
    }
}
