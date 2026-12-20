package com.cinemasub.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.provider.OpenableColumns
import com.cinemasub.app.parser.SubtitleDecoder
import com.cinemasub.app.parser.SubtitleParsers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Bibliothek, Import und Sicherung. [titles] ist die TMDB-Quelle für die Titelzuordnung (Fakes in Tests);
 * [persistPermission] merkt sich eine per SAF gewählte Datei dauerhaft und wirft [SecurityException], wenn die
 * Quelle das nicht erlaubt (typisch für „Öffnen mit“ und „Teilen“).
 */
class SubtitleRepository(
    private val context: Context,
    private val dao: SubtitleFileDao,
    val settings: SettingsRepository,
    private val titles: TitleSearch = TmdbClient,
    private val persistPermission: (Uri) -> Unit = { uri ->
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    },
) {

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
                    val parsed = BackupCodec.decode(bytes.toString(Charsets.UTF_8), settings.settings.value)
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
        // E3: Ohne settings-Block bleibt alles, wie es ist; fehlende Einzelwerte hat decode() schon aus dem aktuellen Stand übernommen.
        parsed.settings?.let { restoredSettings -> settings.update { restoredSettings } }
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

    /**
     * Ergebnis von [import]: die Datei, ob sie neu ist, und bei neuen Dateien die laufende Titelzuordnung. Die läuft im
     * App-Scope weiter, auch wenn der Aufrufer nicht auf sie wartet.
     */
    data class ImportOutcome(val file: SubtitleFile, val isNew: Boolean, val lookup: Deferred<LookupResult>?)

    /**
     * Importiert eine Datei aus der Dateiauswahl (SAF) oder aus „Öffnen mit“/„Teilen“. Wirft bei unlesbaren/leeren Dateien.
     *
     * SAF-URIs werden dauerhaft verlinkt. Erlaubt die Quelle das nicht, kopieren wir den Inhalt nach `filesDir/subtitles`
     * (wie SubDL-Downloads) und speichern die `file://`-URI; der Anzeigename bleibt der Originalname.
     * Doppelt ist eine Datei bei gleicher URI oder bei gleichem Namen und gleichem Inhalt (dieselbe Datei, über einen
     * anderen Weg geöffnet, hat eine andere URI, aber dieselben Bytes).
     */
    suspend fun import(uri: Uri): ImportOutcome = withContext(Dispatchers.IO) {
        dao.getByUri(uri.toString())?.let { return@withContext ImportOutcome(it, isNew = false, lookup = null) }
        val name = displayName(uri)
        val bytes = readBytes(uri)
        val entries = SubtitleParsers.forFileName(name).parse(SubtitleDecoder.decode(bytes))
        require(entries.isNotEmpty()) { "Keine Untertitel in der Datei gefunden" }

        // Dieselbe Datei über einen anderen Weg (Dateiauswahl nach „Öffnen mit“ oder umgekehrt): kein zweiter Eintrag
        findSameContent(name, bytes)?.let { return@withContext ImportOutcome(it, isNew = false, lookup = null) }

        val id = UUID.randomUUID().toString()
        // Erst nach erfolgreicher Prüfung dauerhaft merken, damit Fehlimporte keine Berechtigung hinterlassen
        val storedUri = try {
            persistPermission(uri)
            uri
        } catch (_: SecurityException) {
            copyToAppStorage(id, name, bytes)
        }
        val file = SubtitleFile(
            id = id,
            name = name,
            uri = storedUri.toString(),
            language = Languages.detect(name),
            createdAt = System.currentTimeMillis(),
            fontSizePx = settings.settings.value.defaultFontSize,
            brightnessPercent = settings.settings.value.defaultBrightness,
            keepScreenOn = settings.settings.value.keepScreenOn,
        )
        dao.insert(file)
        ImportOutcome(file, isNew = true, lookup = appScope.async { lookupPoster(file) })
    }

    /** Eine Datei der Bibliothek mit gleichem Namen und gleichem Inhalt (nur lesbare Einträge zählen). */
    private suspend fun findSameContent(name: String, bytes: ByteArray): SubtitleFile? =
        dao.getAll().filter { it.name == name }.firstOrNull { f ->
            runCatching { readBytes(f.uri.toUri()).contentEquals(bytes) }.getOrDefault(false)
        }

    /** Gleiche Namenslogik wie [addDownloaded]: `<id>.<endung>`, Endung srt oder vtt. */
    private fun copyToAppStorage(id: String, name: String, bytes: ByteArray): Uri {
        val ext = name.substringAfterLast('.', "srt").lowercase().takeIf { it == "srt" || it == "vtt" } ?: "srt"
        val target = java.io.File(subtitleDir, "$id.$ext")
        target.writeBytes(bytes)
        return Uri.fromFile(target)
    }

    enum class LookupResult { MATCHED, NO_MATCH, OFFLINE }

    /**
     * Ordnet der Datei per TMDB Titel + Poster zu. Bei Netzwerkfehlern bleibt `posterChecked` false,
     * damit es beim nächsten Start erneut versucht wird. [queryOverride] ersetzt den aus dem Dateinamen abgeleiteten Titel.
     * Ohne Treffer bleibt eine vorhandene Zuordnung unverändert.
     */
    suspend fun lookupPoster(file: SubtitleFile, queryOverride: String? = null): LookupResult {
        if (!titles.isConfigured) return LookupResult.OFFLINE
        val parsed = queryOverride?.takeIf { it.isNotBlank() }
            ?.let { q -> TitleParser.parse(q).let { p -> p.copy(title = p.title.ifBlank { q }) } }
            ?: TitleParser.parse(file.name)
        val match = try {
            titles.findBest(parsed)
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
        // Folgentitel im Hintergrund: Der Treffer steht schon fest, und der Import wartet nur kurz auf MATCHED
        dao.get(file.id)?.let { appScope.launch { lookupEpisodeTitles(listOf(it)) } }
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

    private fun readText(uri: Uri): String = SubtitleDecoder.decode(readBytes(uri))

    private fun readBytes(uri: Uri): ByteArray {
        val input = context.contentResolver.openInputStream(uri) ?: error("Datei kann nicht gelesen werden")
        // Obergrenze gegen versehentlich gewählte Videodateien; echte Untertitel sind weit kleiner
        return input.use { readLimited(it, MAX_SUBTITLE_BYTES) }
            ?: throw IllegalArgumentException("Datei ist zu groß für eine Untertiteldatei")
    }

    private companion object {
        const val MAX_SUBTITLE_BYTES = 20 * 1024 * 1024
    }
}

object Languages {
    val all = listOf(
        "en" to "Englisch", "de" to "Deutsch", "ja" to "Japanisch", "ko" to "Koreanisch",
        "fr" to "Französisch", "es" to "Spanisch", "it" to "Italienisch",
    )

    private val words = mapOf(
        "english" to "en", "englisch" to "en",
        "german" to "de", "deutsch" to "de",
        "japanese" to "ja", "japanisch" to "ja",
        "korean" to "ko", "koreanisch" to "ko",
        "french" to "fr", "französisch" to "fr",
        "spanish" to "es", "spanisch" to "es",
        "italian" to "it", "italienisch" to "it",
    )
    private val codes = all.map { it.first }.toSet()
    /** Zusätze, die nach dem Sprachkürzel stehen dürfen ("Film.en.forced.srt"). */
    private val qualifiers = setOf("forced", "sdh", "cc", "hi", "full")
    private val separators = Regex("""[^\p{L}]+""")

    /** Erkennt die Sprache an ganzen Wörtern des Dateinamens, nicht an Teilstrings. */
    fun detect(name: String): String? {
        val tokens = name.lowercase().substringBeforeLast('.').split(separators).filter { it.isNotEmpty() }
        tokens.lastOrNull { it in words }?.let { return words[it] }
        // Kürzel nur am Namensende ("Film.en.srt"), nie als erstes Wort ("It.srt") oder mittendrin ("Casa.de.Papel")
        return tokens.drop(1).dropLastWhile { it in qualifiers }.lastOrNull()?.takeIf { it in codes }
    }

    fun flag(code: String?): String = when (code) {
        "en" -> "🇬🇧"; "de" -> "🇩🇪"; "ja" -> "🇯🇵"; "ko" -> "🇰🇷"
        "fr" -> "🇫🇷"; "es" -> "🇪🇸"; "it" -> "🇮🇹"; else -> "🎬"
    }
}
