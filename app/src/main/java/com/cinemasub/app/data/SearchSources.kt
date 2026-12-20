package com.cinemasub.app.data

/**
 * Titelsuche für den Such-Screen. Die echte Quelle ist [TmdbClient]; die Schnittstelle erlaubt Fakes in Tests
 * (H-S6). Wirft bei Netzwerkfehlern wie der Client.
 */
interface TitleSearch {
    val isConfigured: Boolean

    /** Alle Film-/Serien-Treffer zu einem Suchtext, in Quell-Reihenfolge. */
    suspend fun searchTitles(query: String): List<TmdbMatch>

    /**
     * Bester Treffer für einen aus dem Dateinamen gelesenen Titel; `null`, wenn nichts gefunden wurde.
     * Das Jahr sucht nicht mit, es gibt nur Punkte (früher ein zweiter, gleicher Abruf ohne Jahr). Wirft bei Netzwerkfehlern.
     */
    suspend fun findBest(parsed: ParsedTitle): TmdbMatch? = best(searchTitles(parsed.title), parsed.year, parsed.isSeries)
}

/** Poster, passendes Jahr und passender Typ (Serie/Film) geben Punkte; bei Gleichstand gewinnt der erste Treffer. */
private fun best(results: List<TmdbMatch>, year: Int?, preferSeries: Boolean): TmdbMatch? = results.maxByOrNull { m ->
    var s = 0
    if (m.posterPath != null) s += 2
    if (year != null && m.year == year.toString()) s += 4
    if ((m.mediaType == "tv") == preferSeries) s += 3
    s
}

/** Untertitel-Quelle für den Such-Screen; die echte Quelle ist [SubdlClient]. Wirft bei Netzwerk- und Dienstfehlern. */
interface SubtitleSource {
    val isConfigured: Boolean

    suspend fun search(tmdbId: Int, mediaType: String, season: Int?, episode: Int?, language: String): List<SubdlSubtitle>

    /** Lädt das Paket und gibt die darin enthaltenen Untertiteldateien zurück. */
    suspend fun download(sub: SubdlSubtitle): List<DownloadedSubtitle>
}
