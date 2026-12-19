package com.cinemasub.app

import androidx.compose.ui.test.hasText
import com.cinemasub.app.data.SubdlSubtitle
import com.cinemasub.app.data.TmdbMatch
import com.cinemasub.app.ui.search.FindState
import com.cinemasub.app.ui.search.SearchError
import org.junit.Test

/** Suche: jeder Zustand über den zustandslosen Screen, mit festen Fake-Daten. */
class SearchScreenshotTest(device: String, qualifiers: String) : ScreenshotHarness(device, qualifiers) {

    private val movie = TmdbMatch(8392, "Mein Nachbar Totoro", "movie", "1988", "/totoro.jpg")
    private val series = TmdbMatch(777, "Dark Harbor", "tv", "2022", "/harbor.jpg")
    private val matches = listOf(movie, series, TmdbMatch(129, "Chihiros Reise ins Zauberland", "movie", "2001", null))

    private fun sub(name: String, lang: String = "en", hi: Boolean = false, fps: String? = null, season: Int? = null, episode: Int? = null, pack: Boolean = false, author: String? = null) =
        SubdlSubtitle(name, lang, season, episode, hi, fps, pack, author, "/subtitle/$name.zip")

    private val subs = listOf(
        sub("My.Neighbor.Totoro.1988.1080p.BluRay.x264", fps = "23.976", author = "cinefan"),
        sub("My.Neighbor.Totoro.1988.720p.WEB-DL.HI", hi = true),
        sub("Tonari.no.Totoro.1988.Remastered", lang = "ja", pack = true),
    )

    private fun shot(name: String, state: FindState = FindState(), configured: Boolean = true) {
        showSearch(state, configured)
        settle { exists(hasText(Sel.SEARCH_TITLE)) }
        capture(name)
    }

    @Test fun start() = shot("suche-start")

    @Test fun nichtEingerichtet() = shot("suche-nicht-eingerichtet", configured = false)

    @Test fun laden() = shot("suche-laden", FindState(query = "totoro", searching = true))

    @Test fun treffer() = shot("suche-treffer", FindState(query = "totoro", searched = true, results = matches))

    @Test fun keineTreffer() = shot("suche-keine-treffer", FindState(query = "xyzzy", searched = true))

    @Test fun fehlerTitelsuche() = shot("suche-fehler-tmdb", FindState(query = "totoro", titleError = SearchError.Offline))

    @Test fun untertitel() = shot("suche-untertitel", FindState(selected = movie, subs = subs, downloading = subs[1].key))

    @Test fun untertitelSerie() = shot("suche-serie", FindState(selected = series))

    @Test fun keineUntertitel() = shot("suche-untertitel-leer", FindState(selected = movie, subs = emptyList()))

    @Test fun fehlerUntertitel() = shot("suche-fehler-subdl", FindState(selected = movie, subsError = SearchError.Service))
}
