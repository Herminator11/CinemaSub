package com.cinemasub.app.data

import com.cinemasub.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TmdbMatch(
    val id: Int,
    val title: String,
    val mediaType: String,
    val year: String?,
    val posterPath: String?,
)

/** Schlanker TMDB-Client (search/multi) – gleiche Quelle wie die Watchlist-App. */
object TmdbClient : TitleSearch {
    const val IMAGE_BASE = "https://image.tmdb.org/t/p/w500"

    override val isConfigured: Boolean get() = BuildConfig.TMDB_API_KEY.isNotBlank()

    /**
     * Sucht den besten Treffer. Gibt `null` zurück, wenn nichts gefunden wurde.
     * Wirft bei Netzwerkfehlern (Aufrufer entscheidet über Wiederholung).
     */
    suspend fun findBest(parsed: ParsedTitle): TmdbMatch? {
        search(parsed.title, parsed.year, parsed.isSeries)?.let { return it }
        // Zweiter Versuch ohne Jahr, falls das Jahr aus dem Dateinamen nicht passte.
        return if (parsed.year != null) search(parsed.title, null, parsed.isSeries) else null
    }

    /**
     * Folgentitel einer Staffel (Folgennummer → Titel). Fehlt eine Übersetzung, ergänzen wir aus dem Englischen.
     * Wirft bei Netzwerkfehlern.
     */
    suspend fun seasonEpisodeNames(tvId: Int, season: Int, language: String): Map<Int, String> {
        val primary = fetchSeason(tvId, season, if (language == "de") "de-DE" else "en-US")
        if (language == "en") return primary
        val english = fetchSeason(tvId, season, "en-US")
        return english + primary // deutsche Titel haben Vorrang, englische füllen Lücken
    }

    private suspend fun fetchSeason(tvId: Int, season: Int, language: String): Map<Int, String> = withContext(Dispatchers.IO) {
        val url = URL("https://api.themoviedb.org/3/tv/$tvId/season/$season?api_key=${BuildConfig.TMDB_API_KEY}&language=$language")
        val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
        try {
            if (conn.responseCode == 404) return@withContext emptyMap()
            parseSeasonEpisodes(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private val placeholderName = Regex("^(Episode|Folge)\\s*\\d+$", RegexOption.IGNORE_CASE)

    /** Liest `episodes[].episode_number/name`; leere Namen und die Platzhalter „Episode N“ zählen als fehlend. */
    fun parseSeasonEpisodes(json: String): Map<Int, String> {
        val arr = JSONObject(json).optJSONArray("episodes") ?: return emptyMap()
        val result = LinkedHashMap<Int, String>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val number = o.optInt("episode_number", -1)
            val name = o.optString("name").trim()
            if (number > 0 && name.isNotEmpty() && !placeholderName.matches(name)) result[number] = name
        }
        return result
    }

    /** Alle Film-/Serien-Treffer zu einem Suchtext, in TMDB-Reihenfolge (für die Titelauswahl). */
    override suspend fun searchTitles(query: String): List<TmdbMatch> =
        fetch(query).filter { it.mediaType == "movie" || it.mediaType == "tv" }

    private suspend fun search(query: String, year: Int?, preferSeries: Boolean): TmdbMatch? {
        val results = fetch(query).filter { it.mediaType == "movie" || it.mediaType == "tv" }
        if (results.isEmpty()) return null
        return results.maxByOrNull { score(it, year, preferSeries) }
    }

    private fun score(m: TmdbMatch, year: Int?, preferSeries: Boolean): Int {
        var s = 0
        if (m.posterPath != null) s += 2
        if (year != null && m.year == year.toString()) s += 4
        if ((m.mediaType == "tv") == preferSeries) s += 3
        return s
    }

    private suspend fun fetch(query: String): List<TmdbMatch> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://api.themoviedb.org/3/search/multi?api_key=${BuildConfig.TMDB_API_KEY}&language=en-US&query=$q")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
        }
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
            (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
                val type = o.optString("media_type")
                val date = o.optString(if (type == "tv") "first_air_date" else "release_date")
                TmdbMatch(
                    id = o.optInt("id"),
                    title = o.optString(if (type == "tv") "name" else "title"),
                    mediaType = type,
                    year = date.take(4).takeIf { it.length == 4 },
                    posterPath = o.optString("poster_path").takeIf { it.isNotBlank() && it != "null" },
                )
            }
        } finally {
            conn.disconnect()
        }
    }
}
