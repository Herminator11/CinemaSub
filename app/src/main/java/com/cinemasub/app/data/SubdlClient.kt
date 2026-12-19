package com.cinemasub.app.data

import com.cinemasub.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * Treffer der SubDL-Suche. Der Download-Pfad enthält den API-Key (so liefert ihn SubDL aus) –
 * er steht deshalb nur intern bereit und wird nie ausgegeben ([toString] blendet ihn aus).
 */
class SubdlSubtitle(
    val releaseName: String,
    val language: String,
    val season: Int?,
    val episode: Int?,
    val hearingImpaired: Boolean,
    val fps: String?,
    val fullSeason: Boolean,
    val author: String?,
    internal val path: String,
) {
    val key: String get() = path.substringBefore('?')
    override fun toString() = "SubdlSubtitle($releaseName, $language)"
}

class DownloadedSubtitle(val fileName: String, val bytes: ByteArray)

class SubdlException(message: String) : IOException(message)

/** Schlanker Client für die SubDL-API v1 (Suche per TMDB-ID, Download als ZIP). */
object SubdlClient : SubtitleSource {
    private const val API = "https://api.subdl.com/api/v1/subtitles"
    private const val DOWNLOAD_HOST = "https://dl.subdl.com"
    private const val MAX_BYTES = 8 * 1024 * 1024

    override val isConfigured: Boolean get() = BuildConfig.SUBDL_API_KEY.isNotBlank()

    override suspend fun search(tmdbId: Int, mediaType: String, season: Int?, episode: Int?, language: String): List<SubdlSubtitle> =
        withContext(Dispatchers.IO) {
            val url = buildString {
                append("$API?api_key=${BuildConfig.SUBDL_API_KEY}&tmdb_id=$tmdbId&type=$mediaType")
                append("&languages=${language.uppercase()}&subs_per_page=30")
                if (mediaType == "tv") {
                    season?.let { append("&season_number=$it") }
                    episode?.let { append("&episode_number=$it") }
                    append("&full_season=1")
                }
            }
            parseSearch(get(url).decodeToString())
        }

    /** Wandelt die API-Antwort in Treffer um; Treffer mit gleichem Download-Pfad werden nur einmal aufgeführt. */
    fun parseSearch(body: String): List<SubdlSubtitle> {
        val json = JSONObject(body)
        if (!json.optBoolean("status", false)) throw SubdlException(json.optString("error", "SubDL-Fehler"))
        val arr = json.optJSONArray("subtitles") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.mapNotNull { o ->
            val path = o.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            SubdlSubtitle(
                releaseName = o.optString("release_name").ifBlank { o.optString("name") },
                language = o.optString("language").lowercase(),
                season = o.optInt("season", -1).takeIf { it > 0 },
                episode = o.optInt("episode", -1).takeIf { it > 0 },
                hearingImpaired = o.optBoolean("hi", false),
                fps = o.optString("fps").takeIf { it.isNotBlank() && it != "null" },
                fullSeason = o.optBoolean("full_season", false),
                author = o.optString("author").takeIf { it.isNotBlank() && it != "null" },
                path = path,
            )
        }.distinctBy { it.key }
    }

    /** Lädt das ZIP und gibt die darin enthaltenen Untertiteldateien (.srt/.vtt) zurück. */
    override suspend fun download(sub: SubdlSubtitle): List<DownloadedSubtitle> = withContext(Dispatchers.IO) {
        extractSubtitles(get(DOWNLOAD_HOST + sub.path))
    }

    private fun get(url: String): ByteArray {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
        }
        try {
            when (val code = conn.responseCode) {
                in 200..299 -> {
                    val out = java.io.ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            if (out.size() > MAX_BYTES) throw SubdlException("Datei ist zu groß")
                        }
                    }
                    return out.toByteArray()
                }
                401, 403 -> throw SubdlException("SubDL lehnt den API-Key ab")
                429 -> throw SubdlException("Tageslimit von SubDL erreicht – bitte später erneut versuchen")
                else -> throw SubdlException("SubDL antwortet mit Fehler $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    private const val MAX_ENTRY_BYTES = 8 * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 32 * 1024 * 1024
    private const val MAX_ENTRIES = 400

    /**
     * Entpackt die Untertiteldateien (.srt/.vtt). Jeder Eintrag und die Gesamtmenge sind begrenzt, damit eine
     * präparierte ZIP-Datei (Zip-Bombe) nicht den Speicher sprengt: zu große Einträge werden übersprungen,
     * eine zu große Gesamtmenge bricht mit einer Meldung ab.
     */
    fun extractSubtitles(zip: ByteArray): List<DownloadedSubtitle> {
        val result = ArrayList<DownloadedSubtitle>()
        var total = 0L
        var seen = 0
        ZipInputStream(ByteArrayInputStream(zip)).use { zin ->
            while (true) {
                val entry = zin.nextEntry ?: break
                if (++seen > MAX_ENTRIES) throw SubdlException("Das Paket enthält zu viele Dateien")
                val name = entry.name.substringAfterLast('/')
                val ext = name.substringAfterLast('.', "").lowercase()
                if (entry.isDirectory || (ext != "srt" && ext != "vtt")) continue
                val data = readBounded(zin, MAX_ENTRY_BYTES) ?: continue
                total += data.size
                if (total > MAX_TOTAL_BYTES) throw SubdlException("Das Paket ist entpackt zu groß")
                result += DownloadedSubtitle(name, data)
            }
        }
        return result
    }

    /** Liest höchstens [max] Bytes; null, wenn der Eintrag größer ist. */
    private fun readBounded(input: java.io.InputStream, max: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            if (out.size() + n > max) return null
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /**
     * Wählt aus mehreren Dateien (z.B. Staffelpaket) die zur Folge passende. Bei einer Serie mit mehreren Dateien
     * und ohne Treffer gibt es bewusst `null` statt einer geratenen Datei; bei Filmen zählt die erste Datei.
     */
    fun pickEntry(files: List<DownloadedSubtitle>, season: Int?, episode: Int?): DownloadedSubtitle? {
        if (files.size <= 1 || season == null || episode == null) return files.firstOrNull()
        val patterns = listOf(
            Regex("""s0*$season[\s._-]*e0*$episode(?!\d)""", RegexOption.IGNORE_CASE),
            Regex("""(?<!\d)0*$season[x]0*$episode(?!\d)""", RegexOption.IGNORE_CASE),
            Regex("""(?<![a-z\d])e0*$episode(?!\d)""", RegexOption.IGNORE_CASE),
        )
        patterns.forEach { p -> files.firstOrNull { p.containsMatchIn(it.fileName) }?.let { return it } }
        return null
    }
}
