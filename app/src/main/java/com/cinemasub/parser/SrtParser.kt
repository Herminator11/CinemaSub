package com.cinemasub.parser

data class ParsedSubtitle(val startTimeMs: Long, val endTimeMs: Long, val text: String)

/** Parser boundary: VTT/ASS parsers can implement the same result model later. */
object SrtParser {
    private val timing = Regex("(\\d{1,2}:\\d{2}:\\d{2}[,.]\\d{1,3})\\s*-->\\s*(\\d{1,2}:\\d{2}:\\d{2}[,.]\\d{1,3})")

    fun parse(input: String): List<ParsedSubtitle> = input.replace("\\r\\n", "\\n").trim()
        .split(Regex("\\n\\s*\\n"))
        .mapNotNull { block ->
            val lines = block.lines().filter { it.isNotBlank() }
            val timingIndex = lines.indexOfFirst { timing.containsMatchIn(it) }
            if (timingIndex < 0) return@mapNotNull null
            val match = timing.find(lines[timingIndex]) ?: return@mapNotNull null
            val start = parseTime(match.groupValues[1]) ?: return@mapNotNull null
            val end = parseTime(match.groupValues[2]) ?: return@mapNotNull null
            if (end <= start) return@mapNotNull null
            ParsedSubtitle(start, end, lines.drop(timingIndex + 1).joinToString("\\n"))
        }
        .sortedBy { it.startTimeMs }

    private fun parseTime(value: String): Long? = runCatching {
        val (h, m, tail) = value.replace(',', '.').split(':')
        val (s, fraction) = tail.split('.')
        h.toLong() * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1_000 + fraction.padEnd(3, '0').take(3).toLong()
    }.getOrNull()
}
