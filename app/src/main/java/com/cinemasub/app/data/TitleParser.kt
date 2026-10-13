package com.cinemasub.app.data

data class ParsedTitle(val title: String, val year: Int?, val isSeries: Boolean)

/** Leitet aus einem Untertitel-Dateinamen (z.B. "My.Neighbor.Totoro.1988.1080p.BluRay.en.srt") Titel, Jahr und Typ ab. */
object TitleParser {
    private val extension = Regex("""\.(srt|vtt|ass|ssa|sub|txt|html?)$""", RegexOption.IGNORE_CASE)
    private val year = Regex("""(?<![\d])(19|20)\d{2}(?![\d])""")
    private val parenYear = Regex("""[(\[]((19|20)\d{2})[)\]]""")
    private val episode = Regex("""\bS\d{1,2}[ ._-]?E\d{1,3}\b|\b\d{1,2}x\d{2}\b|\bSeason \d+\b""", RegexOption.IGNORE_CASE)
    private val junk = Regex(
        """\b(2160p|1080p|1080i|720p|576p|480p|4k|uhd|hdr|blu-?ray|brrip|bdrip|dvdrip|dvd|web-?dl|web-?rip|webrip|hdrip|hdtv|""" +
            """x264|x265|h\.?264|h\.?265|hevc|xvid|aac|ac3|dts|remux|proper|repack|extended|unrated|directors? cut|""" +
            """german|english|deutsch|subs?|subtitles?|forced|sdh|kino)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val trailingLang = Regex("""\s+(en|de|eng|ger|deu|fr|fre|es|spa|it|ita)$""", RegexOption.IGNORE_CASE)

    fun parse(fileName: String): ParsedTitle {
        var s = fileName.substringAfterLast('/').replace(extension, "")
        val paren = parenYear.find(s)
        s = s.replace(Regex("""\[[^\]]*]"""), " ")
        s = s.replace(Regex("""[._]+"""), " ").replace(Regex("""\s+"""), " ").trim()

        val ep = episode.find(s)
        // Jahr in Klammern hat Vorrang ("Blade Runner 2049 (2017)"), sonst das erste Jahr nach dem ersten Wort.
        val parenIdx = paren?.let { s.indexOf("(${it.groupValues[1]})").takeIf { i -> i > 0 } }
        val yearMatch = year.findAll(s).firstOrNull { it.range.first > 0 && (parenIdx == null || it.range.first > parenIdx) }
            ?: year.findAll(s).firstOrNull { it.range.first > 0 }
        val junkMatch = junk.find(s)?.takeIf { it.range.first > 0 }

        val cut = listOfNotNull(ep?.range?.first, parenIdx ?: yearMatch?.range?.first, junkMatch?.range?.first).minOrNull() ?: s.length
        var title = s.substring(0, cut).replace("(", " ").replace(")", " ")
        title = title.replace(Regex("""\s+"""), " ").trim().trimEnd('-', ' ')
        while (trailingLang.containsMatchIn(title)) title = title.replace(trailingLang, "").trim()
        if (title.isBlank()) title = s.trim()

        return ParsedTitle(title, yearMatch?.value?.toInt(), isSeries = ep != null)
    }
}
