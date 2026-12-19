package com.cinemasub.app.data

/**
 * Titelsuche für den Such-Screen. Die echte Quelle ist [TmdbClient]; die Schnittstelle erlaubt Fakes in Tests
 * (H-S6). Wirft bei Netzwerkfehlern wie der Client.
 */
interface TitleSearch {
    val isConfigured: Boolean

    /** Alle Film-/Serien-Treffer zu einem Suchtext, in Quell-Reihenfolge. */
    suspend fun searchTitles(query: String): List<TmdbMatch>
}

/** Untertitel-Quelle für den Such-Screen; die echte Quelle ist [SubdlClient]. Wirft bei Netzwerk- und Dienstfehlern. */
interface SubtitleSource {
    val isConfigured: Boolean

    suspend fun search(tmdbId: Int, mediaType: String, season: Int?, episode: Int?, language: String): List<SubdlSubtitle>

    /** Lädt das Paket und gibt die darin enthaltenen Untertiteldateien zurück. */
    suspend fun download(sub: SubdlSubtitle): List<DownloadedSubtitle>
}
