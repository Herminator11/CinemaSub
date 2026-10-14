package com.cinemasub.app

import com.cinemasub.app.data.EpisodeInfo
import com.cinemasub.app.data.SeriesGroup
import com.cinemasub.app.data.SeriesGrouping
import com.cinemasub.app.data.Single
import com.cinemasub.app.data.SubtitleFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesGroupingTest {
    private fun f(id: String, name: String, title: String? = null, type: String? = null, tmdb: Int? = null, poster: String? = null) =
        SubtitleFile(id = id, name = name, uri = id, language = "en", createdAt = 0, mediaTitle = title, mediaType = type, tmdbId = tmdb, posterPath = poster)

    @Test fun episodeParsing() {
        assertEquals(EpisodeInfo(2, 5), SeriesGrouping.episodeOf(f("a", "Show.S02E05.720p.srt")))
        assertEquals(EpisodeInfo(1, 12), SeriesGrouping.episodeOf(f("a", "show 1x12.srt")))
        assertEquals(EpisodeInfo(3, 1), SeriesGrouping.episodeOf(f("a", "x.srt", title = "Show · S03E01")))
        assertNull(SeriesGrouping.episodeOf(f("a", "Inception.2010.srt")))
        assertEquals("S01E02", EpisodeInfo(1, 2).label)
    }

    @Test fun titleStripsEpisodeSuffix() {
        assertEquals("Breaking Bad", SeriesGrouping.seriesTitle(f("a", "x.srt", title = "Breaking Bad · S01E01")))
        assertEquals("Breaking Bad", SeriesGrouping.seriesTitle(f("a", "Breaking.Bad.S01E01.720p.srt")))
    }

    @Test fun groupsByTmdbIdAndSortsEpisodes() {
        val items = SeriesGrouping.group(listOf(
            f("3", "bb.S02E01.srt", "Breaking Bad", "tv", 1396),
            f("1", "bb.S01E02.srt", "Breaking Bad", "tv", 1396, poster = "/p.jpg"),
            f("2", "bb.S01E01.srt", "Breaking Bad", "tv", 1396),
        ))
        assertEquals(1, items.size)
        val g = items[0] as SeriesGroup
        assertEquals(listOf("2", "1", "3"), g.episodes.map { it.id })
        assertEquals("/p.jpg", g.posterPath)
        assertEquals(listOf(1, 2), g.seasons)
        assertEquals("Breaking Bad", g.title)
    }

    @Test fun singleEpisodeStaysSingleAndMoviesAreUntouched() {
        val items = SeriesGrouping.group(listOf(f("1", "bb.S01E01.srt", "Breaking Bad", "tv", 1396), f("2", "Inception.srt", "Inception", "movie", 27205)))
        assertTrue(items.all { it is Single })
    }

    @Test fun groupSitsWhereItsFirstMemberIs() {
        val items = SeriesGrouping.group(listOf(
            f("m", "Inception.srt", "Inception", "movie", 1),
            f("e2", "bb.S01E02.srt", "Breaking Bad", "tv", 9),
            f("n", "Dune.srt", "Dune", "movie", 2),
            f("e1", "bb.S01E01.srt", "Breaking Bad", "tv", 9),
        ))
        assertEquals(listOf("m", "tmdb:9", "n"), items.map { it.key })
    }

    @Test fun groupsByTitleWhenNoTmdbMatch() {
        val items = SeriesGrouping.group(listOf(f("1", "Some.Show.S01E01.srt"), f("2", "Some Show S01E02.srt")))
        assertEquals(1, items.size)
        assertTrue(items[0] is SeriesGroup)
    }
}
