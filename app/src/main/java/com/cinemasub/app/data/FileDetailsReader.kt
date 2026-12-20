package com.cinemasub.app.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.cinemasub.app.parser.SubtitleDecoder
import com.cinemasub.app.parser.SubtitleParsers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Liest die Angaben für das Sheet „Dateidetails“ im Hintergrund. Wirft nie: Unlesbare Dateien liefern `readable = false`. */
class FileDetailsReader(private val context: Context) {
    private val appDir: String get() = File(context.filesDir, "subtitles").path

    suspend fun read(file: SubtitleFile): FileDetails = withContext(Dispatchers.IO) {
        val uri = file.uri.toUri()
        val content = runCatching { readContent(uri, file.name) }.getOrNull()
        FileDetails(
            name = file.name,
            location = location(uri),
            uri = file.uri,
            readable = content != null,
            sizeBytes = content?.size,
            format = FileDetailsFormat.format(file.name),
            language = file.language,
            cueCount = content?.cues,
            durationMs = content?.durationMs,
            addedAt = file.createdAt,
            title = file.mediaTitle?.substringBefore(" · "),
            year = file.releaseYear,
            mediaType = file.mediaType,
            episode = SeriesGrouping.episodeOf(file)?.label?.let { label ->
                file.episodeTitle?.let { "$label · $it" } ?: label
            },
        )
    }

    private class Content(val size: Long, val cues: Int, val durationMs: Long?)

    private fun readContent(uri: Uri, name: String): Content {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                // Wie beim Import: Mehr als 20 MB ist keine Untertiteldatei; dann nur die Größe zählen.
                if (total <= MAX_PARSE_BYTES) out.write(buf, 0, n)
            }
            out.toByteArray() to total
        } ?: error("Datei kann nicht gelesen werden")
        val (data, total) = bytes
        val entries = if (total <= MAX_PARSE_BYTES) SubtitleParsers.forFileName(name).parse(SubtitleDecoder.decode(data)) else emptyList()
        return Content(querySize(uri) ?: total, entries.size, entries.maxOfOrNull { it.endTimeMs })
    }

    private fun querySize(uri: Uri): Long? = if (uri.scheme == "file") uri.path?.let { File(it).length() }
    else runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
    }.getOrNull()

    private fun location(uri: Uri): FileLocation {
        val documentId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        val label = uri.authority?.let { authority ->
            runCatching {
                context.packageManager.resolveContentProvider(authority, 0)?.loadLabel(context.packageManager)?.toString()
            }.getOrNull()
        }
        return FileDetailsFormat.location(uri.scheme, uri.authority, documentId, uri.path, appDir, label)
    }

    private companion object {
        const val MAX_PARSE_BYTES = 20L * 1024 * 1024
    }
}
