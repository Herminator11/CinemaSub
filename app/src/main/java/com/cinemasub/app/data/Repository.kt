package com.cinemasub.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.cinemasub.app.parser.SubtitleParsers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.nio.charset.Charset
import java.util.UUID

class SubtitleRepository(private val context: Context, private val dao: SubtitleFileDao) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val files: Flow<List<SubtitleFile>> = dao.observeAll()

    /** Schreibt unabhängig vom ViewModel-Lebenszyklus (z.B. beim Verlassen des Players). */
    fun updateAsync(file: SubtitleFile) { appScope.launch { dao.update(file) } }

    suspend fun get(id: String) = dao.get(id)
    suspend fun update(file: SubtitleFile) = dao.update(file)
    suspend fun delete(file: SubtitleFile) = dao.delete(file)
    suspend fun restore(file: SubtitleFile) = dao.insert(file)

    /**
     * Legt eine heruntergeladene Untertiteldatei im App-Speicher ab und fügt sie mit Poster-Daten der Bibliothek hinzu.
     * Wirft bei unlesbaren/leeren Dateien.
     */
    suspend fun addDownloaded(fileName: String, bytes: ByteArray, match: TmdbMatch, language: String, episodeLabel: String?): SubtitleFile =
        withContext(Dispatchers.IO) {
            val dir = java.io.File(context.filesDir, "subtitles").apply { mkdirs() }
            val id = UUID.randomUUID().toString()
            val target = java.io.File(dir, "$id.${fileName.substringAfterLast('.', "srt").lowercase()}")
            target.writeBytes(bytes)
            val uri = Uri.fromFile(target)
            try {
                val entries = SubtitleParsers.forFileName(fileName).parse(readText(uri))
                require(entries.isNotEmpty()) { "Keine Untertitel in der Datei gefunden" }
            } catch (e: Exception) {
                target.delete()
                throw e
            }
            val file = SubtitleFile(
                id = id,
                name = fileName,
                uri = uri.toString(),
                language = language.lowercase(),
                createdAt = System.currentTimeMillis(),
                tmdbId = match.id,
                mediaTitle = if (episodeLabel != null) "${match.title} · $episodeLabel" else match.title,
                mediaType = match.mediaType,
                releaseYear = match.year,
                posterPath = match.posterPath,
                posterChecked = true,
            )
            dao.insert(file)
            file
        }

    /** Importiert eine per SAF gewählte Datei. Wirft bei unlesbaren/leeren Dateien. */
    suspend fun import(uri: Uri): SubtitleFile = withContext(Dispatchers.IO) {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val name = displayName(uri)
        val entries = SubtitleParsers.forFileName(name).parse(readText(uri))
        require(entries.isNotEmpty()) { "Keine Untertitel in der Datei gefunden" }

        dao.getByUri(uri.toString())?.let { return@withContext it }
        val file = SubtitleFile(
            id = UUID.randomUUID().toString(),
            name = name,
            uri = uri.toString(),
            language = Languages.detect(name),
            createdAt = System.currentTimeMillis(),
        )
        dao.insert(file)
        appScope.launch { lookupPoster(file) }
        file
    }

    /**
     * Ordnet der Datei per TMDB Titel + Poster zu. Bei Netzwerkfehlern bleibt `posterChecked` false,
     * damit es beim nächsten Start erneut versucht wird. [queryOverride] ersetzt den aus dem Dateinamen abgeleiteten Titel.
     */
    suspend fun lookupPoster(file: SubtitleFile, queryOverride: String? = null) {
        if (!TmdbClient.isConfigured) return
        val parsed = queryOverride?.takeIf { it.isNotBlank() }
            ?.let { TitleParser.parse(it).let { p -> p.copy(title = p.title.ifBlank { it }) } }
            ?: TitleParser.parse(file.name)
        val match = try {
            TmdbClient.findBest(parsed)
        } catch (e: Exception) {
            return
        }
        val latest = dao.get(file.id) ?: return
        dao.update(
            latest.copy(
                tmdbId = match?.id,
                mediaTitle = match?.title,
                mediaType = match?.mediaType,
                releaseYear = match?.year,
                posterPath = match?.posterPath,
                posterChecked = true,
            ),
        )
    }

    /** Holt Poster für Dateien, die noch nie geprüft wurden (Altbestand oder zuvor offline importiert). */
    suspend fun backfillPosters() {
        dao.getUnchecked().forEach { lookupPoster(it) }
    }

    suspend fun load(file: SubtitleFile): List<SubtitleEntry> = withContext(Dispatchers.IO) {
        SubtitleParsers.forFileName(file.name).parse(readText(Uri.parse(file.uri)))
    }

    private fun displayName(uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment ?: "Untertitel.srt"

    private fun readText(uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Datei kann nicht gelesen werden")
        val utf8 = String(bytes, Charsets.UTF_8)
        // Ungültige UTF-8-Sequenzen => vermutlich Windows-1252/Latin-1 (häufig bei älteren SRTs)
        return if ('�' in utf8) String(bytes, Charset.forName("windows-1252")) else utf8
    }
}

object Languages {
    val all = listOf(
        "en" to "Englisch", "de" to "Deutsch", "ja" to "Japanisch", "ko" to "Koreanisch",
        "fr" to "Französisch", "es" to "Spanisch", "it" to "Italienisch",
    )

    private val hints = mapOf(
        "en" to listOf("english", "englisch", ".en.", "_en", "-en"),
        "de" to listOf("german", "deutsch", ".de.", "_de", "-de"),
        "ja" to listOf("japanese", "japanisch", ".ja.", "_ja", "-ja"),
        "ko" to listOf("korean", "koreanisch", ".ko.", "_ko", "-ko"),
        "fr" to listOf("french", "französisch", ".fr.", "_fr", "-fr"),
        "es" to listOf("spanish", "spanisch", ".es.", "_es", "-es"),
        "it" to listOf("italian", "italienisch", ".it.", "_it", "-it"),
    )

    fun detect(name: String): String? {
        val n = name.lowercase()
        return hints.entries.firstOrNull { (_, keys) -> keys.any { it in n } }?.key
    }

    fun flag(code: String?): String = when (code) {
        "en" -> "🇬🇧"; "de" -> "🇩🇪"; "ja" -> "🇯🇵"; "ko" -> "🇰🇷"
        "fr" -> "🇫🇷"; "es" -> "🇪🇸"; "it" -> "🇮🇹"; else -> "🎬"
    }
}
