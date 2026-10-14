package com.cinemasub.app.data

data class EpisodeInfo(val season: Int, val episode: Int) {
    val label: String get() = "S%02dE%02d".format(season, episode)
}

sealed interface LibraryItem {
    val key: String
}

data class Single(val file: SubtitleFile) : LibraryItem {
    override val key: String get() = file.id
}

/** Mehrere Folgen derselben Serie, Folgen aufsteigend nach Staffel und Folge sortiert. */
data class SeriesGroup(
    override val key: String,
    val title: String,
    val posterPath: String?,
    val year: String?,
    val episodes: List<SubtitleFile>,
) : LibraryItem {
    val seasons: List<Int> get() = episodes.mapNotNull { SeriesGrouping.episodeOf(it)?.season }.distinct().sorted()
    val lastUsed: SubtitleFile? get() = episodes.filter { it.lastUsedAt != null }.maxByOrNull { it.lastUsedAt!! }
}

/** Fasst Folgen derselben Serie zusammen. Reine Funktion ohne Android-Abhängigkeit. */
object SeriesGrouping {
    private val sxe = Regex("""(?<![a-z\d])s(\d{1,2})[\s._-]?e(\d{1,3})(?!\d)""", RegexOption.IGNORE_CASE)
    private val nxn = Regex("""(?<![\d])(\d{1,2})x(\d{2,3})(?!\d)""", RegexOption.IGNORE_CASE)
    private val titleSuffix = Regex("""\s*·\s*S\d{1,2}E\d{1,3}\s*$""", RegexOption.IGNORE_CASE)

    fun episodeOf(f: SubtitleFile): EpisodeInfo? {
        val text = "${f.mediaTitle.orEmpty()} ${f.name}"
        (sxe.find(text) ?: nxn.find(text))?.let { m ->
            return EpisodeInfo(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
        return null
    }

    /** Gruppenschlüssel einer Serien-Folge, sonst null (Film oder unbekannt). */
    fun seriesKey(f: SubtitleFile): String? = when {
        f.mediaType == "tv" && f.tmdbId != null -> "tmdb:${f.tmdbId}"
        f.mediaType == "tv" || (f.mediaType == null && episodeOf(f) != null) -> "t:${LibraryQuery.normalize(seriesTitle(f))}"
        else -> null
    }

    fun seriesTitle(f: SubtitleFile): String {
        f.mediaTitle?.let { return it.replace(titleSuffix, "").trim() }
        return TitleParser.parse(f.name).title
    }

    /**
     * Erzeugt die Anzeigeliste: Serien mit mindestens zwei Folgen werden zu einer Gruppe, die dort steht,
     * wo ihre erste Folge in [files] steht (die Reihenfolge von Sortierung/Filter bleibt erhalten).
     */
    fun group(files: List<SubtitleFile>): List<LibraryItem> {
        val byKey = LinkedHashMap<String, MutableList<SubtitleFile>>()
        files.forEach { f -> seriesKey(f)?.let { byKey.getOrPut(it) { mutableListOf() } += f } }
        val seen = HashSet<String>()
        val result = ArrayList<LibraryItem>()
        for (f in files) {
            val key = seriesKey(f)
            val members = key?.let { byKey[it] }
            if (key == null || members == null || members.size < 2) {
                result += Single(f)
            } else if (seen.add(key)) {
                val sorted = members.sortedWith(
                    compareBy<SubtitleFile>({ episodeOf(it)?.season ?: Int.MAX_VALUE }, { episodeOf(it)?.episode ?: Int.MAX_VALUE }, { it.name }),
                )
                result += SeriesGroup(
                    key = key,
                    title = seriesTitle(sorted.first()),
                    posterPath = sorted.firstNotNullOfOrNull { it.posterPath },
                    year = sorted.firstNotNullOfOrNull { it.releaseYear },
                    episodes = sorted,
                )
            }
        }
        return result
    }
}
