package com.cinemasub.app

import com.cinemasub.app.data.LibraryFilter
import com.cinemasub.app.data.LibraryQuery
import com.cinemasub.app.data.SortMode
import com.cinemasub.app.data.SubtitleFile
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryQueryTest {
    private fun f(id: String, name: String, title: String? = null, type: String? = null, year: String? = null,
                  pos: Long = 0, lang: String? = null, created: Long = 0, used: Long? = null) =
        SubtitleFile(id = id, name = name, uri = id, language = lang, createdAt = created, lastUsedAt = used,
            mediaTitle = title, mediaType = type, releaseYear = year, lastPositionMs = pos)

    private val amelie = f("1", "Amelie.2001.en.srt", "Amélie", "movie", "2001", created = 3, used = 30)
    private val bad = f("2", "Breaking.Bad.S01E01.srt", "Breaking Bad", "tv", "2008", pos = 5000, lang = "en", created = 1, used = 10)
    private val dune = f("3", "dune_2021.srt", null, null, null, lang = "de", created = 2)
    private val all = listOf(amelie, bad, dune)

    private fun ids(l: List<SubtitleFile>) = l.map { it.id }

    @Test fun searchIgnoresAccentsAndCase() = assertEquals(listOf("1"), ids(LibraryQuery.apply(all, query = "AMELIE")))
    @Test fun searchMatchesFileNameWithoutTitle() = assertEquals(listOf("3"), ids(LibraryQuery.apply(all, query = "dune 2021")))
    @Test fun searchFindsEpisodeTitle() {
        val withTitle = bad.copy(episodeTitle = "Die Katze ist im Sack")
        assertEquals(listOf("2"), ids(LibraryQuery.apply(listOf(amelie, withTitle, dune), query = "katze sack")))
    }
    @Test fun searchRequiresAllWords() = assertEquals(emptyList<String>(), ids(LibraryQuery.apply(all, query = "bad amelie")))
    @Test fun filterMoviesAndSeries() {
        assertEquals(listOf("1"), ids(LibraryQuery.apply(all, filter = LibraryFilter.MOVIES)))
        assertEquals(listOf("2"), ids(LibraryQuery.apply(all, filter = LibraryFilter.SERIES)))
    }
    @Test fun filterStartedAndNew() {
        assertEquals(listOf("2"), ids(LibraryQuery.apply(all, filter = LibraryFilter.STARTED)))
        assertEquals(setOf("1", "3"), ids(LibraryQuery.apply(all, filter = LibraryFilter.NEW)).toSet())
    }
    @Test fun filterByLanguage() = assertEquals(listOf("3"), ids(LibraryQuery.apply(all, language = "de")))
    @Test fun sortRecentUsesCreatedWhenNeverUsed() =
        assertEquals(listOf("1", "2", "3"), ids(LibraryQuery.apply(all, sort = SortMode.RECENT)))
    @Test fun sortTitle() = assertEquals(listOf("1", "2", "3"), ids(LibraryQuery.apply(all, sort = SortMode.TITLE)))
    @Test fun sortYearNewestFirstUnknownLast() =
        assertEquals(listOf("2", "1", "3"), ids(LibraryQuery.apply(all, sort = SortMode.YEAR)))
    @Test fun sortAdded() = assertEquals(listOf("1", "3", "2"), ids(LibraryQuery.apply(all, sort = SortMode.ADDED)))
}
