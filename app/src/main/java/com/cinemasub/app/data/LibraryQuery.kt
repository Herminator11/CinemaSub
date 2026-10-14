package com.cinemasub.app.data

import java.text.Normalizer

enum class SortMode(val label: String) {
    RECENT("Zuletzt genutzt"),
    TITLE("Titel A–Z"),
    YEAR("Erscheinungsjahr"),
    ADDED("Hinzugefügt"),
}

enum class LibraryFilter(val label: String) {
    ALL("Alle"),
    MOVIES("Filme"),
    SERIES("Serien"),
    STARTED("Angefangen"),
    NEW("Neu"),
}

/** Suche, Filter und Sortierung der Titelliste – reine Funktion, damit sie sich leicht testen lässt. */
object LibraryQuery {
    fun displayTitle(f: SubtitleFile): String = f.mediaTitle ?: f.name.substringBeforeLast('.')

    fun apply(
        files: List<SubtitleFile>,
        query: String = "",
        sort: SortMode = SortMode.RECENT,
        filter: LibraryFilter = LibraryFilter.ALL,
        language: String? = null,
    ): List<SubtitleFile> {
        val tokens = normalize(query).split(' ').filter { it.isNotBlank() }
        val filtered = files.filter { f ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.MOVIES -> f.mediaType == "movie"
                LibraryFilter.SERIES -> f.mediaType == "tv"
                LibraryFilter.STARTED -> f.lastPositionMs > 0
                LibraryFilter.NEW -> f.lastPositionMs == 0L
            }
            val matchesLanguage = language == null || f.language == language
            val haystack = normalize("${f.mediaTitle.orEmpty()} ${f.episodeTitle.orEmpty()} ${f.name} ${f.releaseYear.orEmpty()}")
            matchesFilter && matchesLanguage && tokens.all { it in haystack }
        }
        return when (sort) {
            SortMode.RECENT -> filtered.sortedByDescending { it.lastUsedAt ?: it.createdAt }
            SortMode.TITLE -> filtered.sortedBy { normalize(displayTitle(it)) }
            SortMode.YEAR -> filtered.sortedWith(
                compareByDescending<SubtitleFile> { it.releaseYear?.toIntOrNull() ?: Int.MIN_VALUE }
                    .thenBy { normalize(displayTitle(it)) },
            )
            SortMode.ADDED -> filtered.sortedByDescending { it.createdAt }
        }
    }

    /** Klein, ohne Akzente und Sonderzeichen: „Amélie“ findet man auch mit „amelie“. */
    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[._\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
