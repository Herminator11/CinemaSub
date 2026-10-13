package com.cinemasub.app.parser

import com.cinemasub.app.data.SubtitleEntry

interface SubtitleParser {
    fun parse(content: String): List<SubtitleEntry>
}

/** Wählt anhand der Dateiendung den Parser. VTT/ASS können hier später ergänzt werden. */
object SubtitleParsers {
    fun forFileName(name: String): SubtitleParser = when (name.substringAfterLast('.', "").lowercase()) {
        else -> SrtParser
    }
}

object SrtParser : SubtitleParser {
    private val timeLine = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})"""
    )
    private val tags = Regex("""<[^>]*>|\{\\[^}]*\}""")

    override fun parse(content: String): List<SubtitleEntry> {
        val text = content.removePrefix("﻿").replace("\r\n", "\n").replace('\r', '\n')
        val result = ArrayList<SubtitleEntry>()
        for (block in text.split(Regex("\n{2,}"))) {
            val lines = block.trim('\n').lines()
            val timeIdx = lines.indexOfFirst { timeLine.containsMatchIn(it) }
            if (timeIdx < 0) continue
            val m = timeLine.find(lines[timeIdx])!!.groupValues
            val start = toMs(m[1], m[2], m[3], m[4])
            val end = toMs(m[5], m[6], m[7], m[8])
            val body = lines.drop(timeIdx + 1).joinToString("\n") { it.replace(tags, "").trim() }.trim()
            if (body.isEmpty()) continue
            val number = lines.take(timeIdx).lastOrNull()?.trim()?.toIntOrNull() ?: (result.size + 1)
            result += SubtitleEntry(number, start, end, body)
        }
        return result.sortedBy { it.startTimeMs }
    }

    private fun toMs(h: String, m: String, s: String, frac: String): Long =
        h.toLong() * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1000 + frac.padEnd(3, '0').toLong()
}
