package com.cinemasub.app.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Angaben für das Sheet „Dateidetails“. [readable] ist `false`, wenn die Datei nicht mehr gelesen werden kann
 * (Berechtigung weg, gelöscht); dann fehlen Größe, Anzahl und Länge.
 */
data class FileDetails(
    val name: String,
    val location: FileLocation,
    val uri: String,
    val readable: Boolean,
    val sizeBytes: Long?,
    val format: String,
    val language: String?,
    val cueCount: Int?,
    val durationMs: Long?,
    val addedAt: Long,
    val title: String?,
    val year: String?,
    val mediaType: String?,
    val episode: String?,
)

/** Wo eine Datei liegt, lesbar gemacht. Die Texte dazu kommen aus `strings_home.xml`. */
sealed interface FileLocation {
    /** Gerätespeicher über den Dateien-Anbieter; [primary] = interner Speicher, sonst SD-Karte/USB. */
    data class Device(val primary: Boolean, val folder: String) : FileLocation
    /** Downloads-Anbieter ohne bekannten Ordner. */
    data object Downloads : FileLocation
    /** Im App-Speicher (`filesDir/subtitles`): von SubDL heruntergeladen oder per „Öffnen mit“/„Teilen“ kopiert. */
    data object AppStorage : FileLocation
    /** Alles andere: Anbietername, Authority oder Pfad. */
    data class Other(val label: String) : FileLocation
}

/** Reine Hilfsfunktionen ohne Android, damit sie auf der JVM testbar sind. */
object FileDetailsFormat {
    const val EXTERNAL_STORAGE = "com.android.externalstorage.documents"
    const val DOWNLOADS = "com.android.providers.downloads.documents"
    private const val INTERNAL_ROOT = "/storage/emulated/0/"

    /**
     * Ordnet eine URI einem Speicherort zu. [documentId] ist die Dokument-ID der SAF-URI
     * (`DocumentsContract.getDocumentId`), [filePath] der Pfad einer `file://`-URI, [appDir] der Ordner der
     * heruntergeladenen Untertitel. [providerLabel] ist der Name des Anbieters, falls bekannt.
     */
    fun location(
        scheme: String?, authority: String?, documentId: String?, filePath: String?, appDir: String, providerLabel: String? = null,
    ): FileLocation = when {
        scheme == "file" && filePath != null && filePath.startsWith(appDir.trimEnd('/') + "/") -> FileLocation.AppStorage
        scheme == "file" && filePath != null -> pathLocation(filePath)
        authority == EXTERNAL_STORAGE && documentId != null -> {
            val volume = documentId.substringBefore(':')
            FileLocation.Device(primary = volume == "primary", folder = parentFolder(documentId.substringAfter(':', "")))
        }
        authority == DOWNLOADS -> documentId?.takeIf { it.startsWith("raw:") }?.let { pathLocation(it.removePrefix("raw:")) }
            ?: FileLocation.Downloads
        else -> FileLocation.Other(providerLabel ?: authority ?: scheme ?: "")
    }

    /** Ein Pfad im Dateisystem: unter dem internen Speicher als Ordner, sonst der übergeordnete Pfad. */
    private fun pathLocation(path: String): FileLocation =
        if (path.startsWith(INTERNAL_ROOT)) FileLocation.Device(true, parentFolder(path.removePrefix(INTERNAL_ROOT)))
        else FileLocation.Other(path.substringBeforeLast('/', path))

    /** „Download/Kino/x.srt“ → „Download/Kino“, „x.srt“ → „“. */
    private fun parentFolder(relative: String): String = relative.substringBeforeLast('/', "").trim('/')

    /** Größe mit deutschem Komma, 1000er-Stufen wie Android (`Formatter.formatShortFileSize`): „512 B“, „45,4 kB“, „1,2 MB“. */
    fun size(bytes: Long): String = when {
        bytes < 1000 -> "$bytes B"
        bytes < 1_000_000 -> String.format(Locale.GERMANY, "%.1f kB", bytes / 1000.0)
        bytes < 1_000_000_000 -> String.format(Locale.GERMANY, "%.1f MB", bytes / 1_000_000.0)
        else -> String.format(Locale.GERMANY, "%.1f GB", bytes / 1_000_000_000.0)
    }

    /** Länge als `HH:MM:SS`. */
    fun duration(ms: Long): String {
        val s = ms.coerceAtLeast(0) / 1000
        return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    }

    /** „20. Dezember 2026, 14:05“ in der Zeitzone des Geräts. */
    fun dateTime(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("d. MMMM yyyy, HH:mm", Locale.GERMAN).format(Instant.ofEpochMilli(epochMs).atZone(zone))

    /** Kurzname des Formats aus der Endung, z. B. „SRT“. */
    fun format(name: String): String = name.substringAfterLast('.', "").uppercase().ifBlank { "SRT" }

    /** Mime-Typ für „Öffnen mit…“. */
    fun mimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "srt" -> "application/x-subrip"
        "vtt" -> "text/vtt"
        else -> "text/plain"
    }
}
