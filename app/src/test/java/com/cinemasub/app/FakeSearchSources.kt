package com.cinemasub.app

import com.cinemasub.app.data.DownloadedSubtitle
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.SubtitleSource
import com.cinemasub.app.data.TitleSearch
import com.cinemasub.app.data.TmdbMatch

/** Titelsuche ohne Netzwerk: liefert [results] oder wirft [error]; zählt die Aufrufe. */
class FakeTitleSearch(
    var results: List<TmdbMatch> = emptyList(),
    var error: Exception? = null,
) : TitleSearch {
    val queries = mutableListOf<String>()
    override var isConfigured = true
    override suspend fun searchTitles(query: String): List<TmdbMatch> {
        queries += query
        error?.let { throw it }
        return results
    }
}

/** Untertitel-Quelle ohne Netzwerk: feste Treffer und Download-Inhalte. */
class FakeSubtitleSource(
    var subs: List<SubdlSubtitle> = emptyList(),
    var files: List<DownloadedSubtitle> = emptyList(),
    var error: Exception? = null,
) : SubtitleSource {
    override val isConfigured = true
    override suspend fun search(tmdbId: Int, mediaType: String, season: Int?, episode: Int?, language: String): List<SubdlSubtitle> {
        error?.let { throw it }
        return subs
    }
    override suspend fun download(sub: SubdlSubtitle): List<DownloadedSubtitle> {
        error?.let { throw it }
        return files
    }
}
