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

class SubtitleRepository(private val context: Context, private val dao: SubtitleFileDao, val settings: SettingsRepository) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val files: Flow<List<SubtitleFile>> = dao.observeAll()

    /** Speichert den Player-Zustand unabhängig vom ViewModel-Lebenszyklus und ändert nur die Player-Spalten. */
    fun savePlayerState(
        id: String, offsetMs: Long, position: Long, speed: Float, fontSize: Int, brightness: Int?, keepOn: Boolean,
        usedAt: Long?, wallMs: Long?, running: Boolean,
    ) {
        appScope.launch { dao.updatePlayerState(id, offsetMs, position, speed, fontSize, brightness, keepOn, usedAt, wallMs, running) }
    }

    suspend fun resetProgress(id: String) = dao.resetProgress(id)

    /** Stellt den Fortschritt eines Titels (Position, Sync, Tempo, Lauf-Zustand) aus einer früheren Kopie wieder her. */
    suspend fun restoreProgress(f: SubtitleFile) = dao.updatePlayerState(
        f.id, f.offsetMs, f.lastPositionMs, f.playbackSpeed, f.fontSizePx, f.brightnessPercent, f.keepScreenOn, f.lastUsedAt, f.lastSavedWallMs, f.wasRunning,
    )

    suspend fun setLanguage(id: String, language: String?) = dao.updateLanguage(id, language)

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
                fontSizePx = settings.settings.value.defaultFontSize,
                brightnessPercent = settings.settings.value.defaultBrightness,
                keepScreenOn = settings.settings.value.keepScreenOn,
            )
            dao.insert(file)
            file
        }

    // --- Sicherung ---

    private val subtitleDir: java.io.File get() = java.io.File(context.filesDir, "subtitles").apply { mkdirs() }

    /** Schreibt Bibliothek, Einstellungen und alle lesbaren Untertiteldateien in ein ZIP. `library.json` steht zuerst. */
    suspend fun exportBackup(out: java.io.OutputStream): Int = withContext(Dispatchers.IO) {
        val files = dao.getAll()
        val entries = files.map { f ->
            val readable = BackupUris.isAllowed(f.uri, subtitleDir.path) &&
                runCatching { context.contentResolver.openInputStream(Uri.parse(f.uri))?.use { it.read() >= -1 } == true }.getOrDefault(false)
            val ext = f.name.substringAfterLast('.', "srt").lowercase().takeIf { it == "srt" || it == "vtt" } ?: "srt"
            BackupEntry(f, if (readable) "subtitles/${f.id}.$ext" else null)
        }
        java.util.zip.ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry(BackupCodec.LIBRARY_NAME))
            zip.write(BackupCodec.encode(entries, settings.settings.value, System.currentTimeMillis()).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            entries.forEach { e ->
                val name = e.contentName ?: return@forEach
                zip.putNextEntry(java.util.zip.ZipEntry(name))
                context.contentResolver.openInputStream(Uri.parse(e.file.uri))?.use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        entries.size
    }

    /** Stellt eine Sicherung zusammenführend wieder her (siehe [BackupCodec.decide]). Wirft bei ungültigen Dateien. */
    suspend fun importBackup(input: java.io.InputStream): ImportResult = withContext(Dispatchers.IO) {
        val maxFile = 8 * 1024 * 1024
        var data: BackupData? = null
        val plan = HashMap<String, Pair<BackupEntry, MergeAction>>() // contentName -> Eintrag
        val restored = HashMap<String, SubtitleFile>()                // id -> Datei mit neuer lokaler URI
        var added = 0; var updated = 0; var skipped = 0
        val existing = dao.getAll().associateBy { it.id }

        java.util.zip.ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                if (entry.name == BackupCodec.LIBRARY_NAME) {
                    val bytes = readLimited(zip, 20 * 1024 * 1024) ?: throw IllegalArgumentException("Die Sicherung ist beschädigt (library.json zu groß)")
                    val parsed = BackupCodec.decode(bytes.toString(Charsets.UTF_8))
                    data = parsed
                    parsed.entries.forEach { e ->
                        val action = BackupCodec.decide(existing[e.file.id], e.file)
                        e.contentName?.let { plan[it] = e to action }
                    }
                } else {
                    // Die Zieldatei benennen wir selbst – der Pfad aus dem ZIP wird nie zum Schreiben verwendet.
                    val (e, action) = plan[entry.name] ?: continue
                    if (data == null || action == MergeAction.SKIP) continue
                    val ext = if (entry.name.endsWith(".vtt", ignoreCase = true)) "vtt" else "srt"
                    val target = java.io.File(subtitleDir, "${e.file.id}.$ext")
                    val bytes = readLimited(zip, maxFile) ?: continue
                    target.writeBytes(bytes)
                    restored[e.file.id] = e.file.copy(uri = Uri.fromFile(target).toString())
                }
            }
        }
        val parsed = data ?: throw IllegalArgumentException("Die Datei enthält keine ${BackupCodec.LIBRARY_NAME}")
        var missing = 0
        parsed.entries.forEach { e ->
            val id = e.file.id
            val action = BackupCodec.decide(existing[id], e.file)
            if (action == MergeAction.SKIP) { skipped++; return@forEach }
            val restoredFile = restored[id]
            val keepExistingFile = restoredFile == null && action == MergeAction.UPDATE && existing[id] != null
            val file = when {
                restoredFile != null -> restoredFile
                keepExistingFile -> e.file.copy(uri = existing.getValue(id).uri)
                else -> e.file.copy(uri = e.file.uri.takeIf { BackupUris.isAllowed(it, subtitleDir.path) } ?: "")
            }
            if (restoredFile == null && !keepExistingFile) missing++
            dao.insert(file)
            if (action == MergeAction.ADD) added++ else updated++
        }
        settings.update { parsed.settings }
        ImportResult(added, updated, skipped, missing)
    }

    /** Liest höchstens [max] Bytes; null, wenn der Eintrag größer ist (Schutz vor manipulierten ZIPs). */
    private fun readLimited(input: java.io.InputStream, max: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > max) return null
        }
        return out.toByteArray()
    }

    // --- Speicher ---

    data class StorageInfo(val files: Int, val bytes: Long, val orphanFiles: Int, val orphanBytes: Long)

    suspend fun storageInfo(): StorageInfo = withContext(Dispatchers.IO) {
        val used = dao.getAll().map { it.uri }.toSet()
        val all = subtitleDir.listFiles().orEmpty().filter { it.isFile }
        val orphans = all.filter { Uri.fromFile(it).toString() !in used }
        StorageInfo(all.size, all.sumOf { it.length() }, orphans.size, orphans.sumOf { it.length() })
    }

    /** Löscht heruntergeladene Dateien, die zu keinem Titel mehr gehören. Gibt die Zahl der gelöschten Dateien zurück. */
    suspend fun cleanupOrphans(): Int = withContext(Dispatchers.IO) {
        val used = dao.getAll().map { it.uri }.toSet()
        subtitleDir.listFiles().orEmpty().filter { it.isFile && Uri.fromFile(it).toString() !in used }.count { it.delete() }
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
            fontSizePx = settings.settings.value.defaultFontSize,
            brightnessPercent = settings.settings.value.defaultBrightness,
            keepScreenOn = settings.settings.value.keepScreenOn,
        )
        dao.insert(file)
        appScope.launch { lookupPoster(file) }
        file
    }

    enum class LookupResult { MATCHED, NO_MATCH, OFFLINE }

    /**
     * Ordnet der Datei per TMDB Titel + Poster zu. Bei Netzwerkfehlern bleibt `posterChecked` false,
     * damit es beim nächsten Start erneut versucht wird. [queryOverride] ersetzt den aus dem Dateinamen abgeleiteten Titel.
     * Ohne Treffer bleibt eine vorhandene Zuordnung unverändert.
     */
    suspend fun lookupPoster(file: SubtitleFile, queryOverride: String? = null): LookupResult {
        if (!TmdbClient.isConfigured) return LookupResult.OFFLINE
        val parsed = queryOverride?.takeIf { it.isNotBlank() }
            ?.let { q -> TitleParser.parse(q).let { p -> p.copy(title = p.title.ifBlank { q }) } }
            ?: TitleParser.parse(file.name)
        val match = try {
            TmdbClient.findBest(parsed)
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            return LookupResult.OFFLINE
        }
        val latest = dao.get(file.id) ?: return LookupResult.NO_MATCH
        if (match == null) {
            // Nichts gefunden: eine bereits gute Zuordnung nicht überschreiben
            dao.markPosterChecked(file.id)
            return LookupResult.NO_MATCH
        }
        val changedShow = match.id != latest.tmdbId || match.mediaType != latest.mediaType
        dao.updateMatch(file.id, match.id, match.title, match.mediaType, match.year, match.posterPath, resetEpisode = changedShow)
        dao.get(file.id)?.let { lookupEpisodeTitles(listOf(it)) }
        return LookupResult.MATCHED
    }

    /**
     * Holt die Folgentitel von TMDB (eine Anfrage pro Serie und Staffel). Bei Netzwerkfehlern bleibt `episodeTitleChecked`
     * false, damit es später erneut versucht wird.
     */
    suspend fun lookupEpisodeTitles(files: List<SubtitleFile>) {
        if (!TmdbClient.isConfigured) return
        val candidates = files.filter { it.mediaType == "tv" && it.tmdbId != null && !it.episodeTitleChecked }
        val withEpisode = candidates.mapNotNull { f -> SeriesGrouping.episodeOf(f)?.let { f to it } }
        val withoutEpisode = candidates - withEpisode.map { it.first }.toSet()
        withoutEpisode.forEach { f -> dao.setEpisodeTitle(f.id, null) }
        val language = settings.settings.value.episodeTitleLanguage
        withEpisode.groupBy { (f, ep) -> f.tmdbId!! to ep.season }.forEach { (key, list) ->
            val names = try {
                TmdbClient.seasonEpisodeNames(key.first, key.second, language)
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                return@forEach
            }
            list.forEach { (f, ep) -> dao.setEpisodeTitle(f.id, names[ep.episode]) }
        }
    }

    suspend fun backfillEpisodeTitles() {
        lookupEpisodeTitles(dao.getAll().filter { it.mediaType == "tv" && !it.episodeTitleChecked })
    }

    /** Nach einem Sprachwechsel: alle Folgentitel verwerfen und neu laden. */
    suspend fun reloadEpisodeTitles() {
        dao.resetEpisodeTitles()
        backfillEpisodeTitles()
    }

    /** Holt Poster für Dateien, die noch nie geprüft wurden (Altbestand oder zuvor offline importiert). */
    suspend fun backfillPosters() {
        dao.getUnchecked().forEach { lookupPoster(it) }
        backfillEpisodeTitles()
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
