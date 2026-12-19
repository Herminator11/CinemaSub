package com.cinemasub.app

import com.cinemasub.app.data.SubtitleFile

/**
 * Feste Testdaten für die Screenshot-Tests. Alle Dateien gelten als „geprüft“ (Poster und Folgentitel),
 * damit die App beim Start keine Anfrage an TMDB stellt. Zeitpunkte sind fest, damit die Bilder reproduzierbar sind.
 */
object ScreenshotFixtures {
    const val RESUME_ID = "totoro"
    const val RESUME_NAME = "Mein Nachbar Totoro.en.srt"
    const val SERIES_TITLE = "Dark Harbor"
    const val SRT_URI = "content://test/totoro.srt"

    val SRT = """
        1
        00:02:30,000 --> 00:02:50,000
        Papa, schau mal –
        das Haus ist ja riesig!

        2
        01:26:00,000 --> 01:26:04,000
        Bis bald.
    """.trimIndent()

    private const val DAY = 86_400_000L
    private const val BASE = 1_793_000_000_000L

    private fun file(
        id: String, name: String, language: String?, age: Long, lastUsedAgo: Long? = null, position: Long = 0, offset: Long = 0,
        title: String? = null, type: String? = null, year: String? = null, poster: String? = null, tmdb: Int? = null, episode: String? = null,
    ) = SubtitleFile(
        id = id, name = name, uri = if (id == RESUME_ID) SRT_URI else "content://test/$id.srt", language = language,
        offsetMs = offset, lastPositionMs = position, createdAt = BASE - age * DAY, lastUsedAt = lastUsedAgo?.let { BASE - it * DAY },
        tmdbId = tmdb, mediaTitle = title, mediaType = type, releaseYear = year, posterPath = poster,
        posterChecked = true, episodeTitle = episode, episodeTitleChecked = true,
    )

    val files = listOf(
        file(RESUME_ID, RESUME_NAME, "en", 9, 0, position = 155_000, offset = 1_500, title = "Mein Nachbar Totoro", type = "movie", year = "1988", poster = "/totoro.jpg", tmdb = 8392),
        file("chihiro", "Chihiros Reise ins Zauberland.ja.srt", "ja", 20, 6, position = 4_512_000, offset = -300, title = "Chihiros Reise ins Zauberland", type = "movie", year = "2001", poster = "/chihiro.jpg", tmdb = 129),
        file("schloss", "Das wandelnde Schloss (2004) Remastered Extended Edition 1080p.de.forced.srt", "de", 30, 14, title = "Das wandelnde Schloss", type = "movie", year = "2004", poster = "/schloss.jpg", tmdb = 4935),
        file("neu", "Untertitel.srt", null, 40),
        file("dh1", "Dark.Harbor.S01E01.en.srt", "en", 12, 3, position = 1_800_000, title = "$SERIES_TITLE · S01E01", type = "tv", year = "2022", poster = "/harbor.jpg", tmdb = 777, episode = "Ankunft"),
        file("dh2", "Dark.Harbor.S01E02.en.srt", "en", 12, null, title = "$SERIES_TITLE · S01E02", type = "tv", year = "2022", poster = "/harbor.jpg", tmdb = 777, episode = "Nebel"),
        file("dh3", "Dark.Harbor.S01E03.en.srt", "en", 12, null, title = "$SERIES_TITLE · S01E03", type = "tv", year = "2022", poster = "/harbor.jpg", tmdb = 777, episode = "Die Flut"),
    )
}
