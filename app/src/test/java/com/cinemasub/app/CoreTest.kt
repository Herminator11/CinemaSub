package com.cinemasub.app

import com.cinemasub.app.engine.SubtitleLookup
import com.cinemasub.app.engine.SynchronizationEngine
import com.cinemasub.app.parser.SrtParser
import org.junit.Assert.assertEquals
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
