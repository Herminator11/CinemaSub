package com.cinemasub.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Ein Titel in der Sicherung; [contentName] ist der Pfad der Untertiteldatei im ZIP (oder null, wenn sie nicht lesbar war). */
class BackupEntry(val file: SubtitleFile, val contentName: String?)

/** [settings] ist null, wenn die Sicherung keinen `settings`-Block enthält; dann bleiben die aktuellen Einstellungen (E3). */
class BackupData(val version: Int, val exportedAt: Long, val entries: List<BackupEntry>, val settings: AppSettings?)

enum class MergeAction { ADD, UPDATE, SKIP }

data class ImportResult(val added: Int, val updated: Int, val skipped: Int, val missingFiles: Int)

/**
 * Welche Untertitel-URIs eine Sicherung enthalten oder wiederherstellen darf: `content://` (Dateiauswahl von Android)
 * und Dateien im eigenen Untertitel-Ordner der App. Alles andere (z.B. `file://` auf andere App-Dateien) wird verworfen,
 * damit eine fremde Sicherung keine privaten Dateien in die nächste Sicherung einschleusen kann.
 */
object BackupUris {
    fun isAllowed(uri: String, subtitleDir: String): Boolean {
        val parsed = runCatching { java.net.URI(uri) }.getOrNull() ?: return false
        return when (parsed.scheme?.lowercase()) {
            "content" -> true
            "file" -> {
                val path = parsed.path ?: return false
                val canonical = runCatching { java.io.File(path).canonicalPath }.getOrNull() ?: return false
                val dir = runCatching { java.io.File(subtitleDir).canonicalPath }.getOrNull() ?: return false
                canonical.startsWith(dir + java.io.File.separator)
            }
            else -> false
        }
    }
}

/** JSON-Format der Sicherung (`library.json` im ZIP) und die Zusammenführungsregeln. Ohne Android-Abhängigkeit testbar. */
object BackupCodec {
    const val VERSION = 1
    const val LIBRARY_NAME = "library.json"

    fun encode(entries: List<BackupEntry>, settings: AppSettings, exportedAt: Long): String {
        val arr = JSONArray()
        entries.forEach { e ->
            val f = e.file
            arr.put(
                JSONObject()
                    .put("id", f.id).put("name", f.name).put("uri", f.uri)
                    .put("language", f.language ?: JSONObject.NULL)
                    .put("offsetMs", f.offsetMs).put("lastPositionMs", f.lastPositionMs)
                    .put("playbackSpeed", f.playbackSpeed.toDouble()).put("fontSizePx", f.fontSizePx)
                    .put("brightnessPercent", f.brightnessPercent ?: JSONObject.NULL)
                    .put("keepScreenOn", f.keepScreenOn)
                    .put("createdAt", f.createdAt).put("lastUsedAt", f.lastUsedAt ?: JSONObject.NULL)
                    .put("tmdbId", f.tmdbId ?: JSONObject.NULL).put("mediaTitle", f.mediaTitle ?: JSONObject.NULL)
                    .put("mediaType", f.mediaType ?: JSONObject.NULL).put("releaseYear", f.releaseYear ?: JSONObject.NULL)
                    .put("posterPath", f.posterPath ?: JSONObject.NULL).put("posterChecked", f.posterChecked)
                    .put("episodeTitle", f.episodeTitle ?: JSONObject.NULL).put("episodeTitleChecked", f.episodeTitleChecked)
                    .put("contentName", e.contentName ?: JSONObject.NULL),
            )
        }
        return JSONObject()
            .put("app", "CinemaSub").put("version", VERSION).put("exportedAt", exportedAt)
            .put("settings", settings.toJson()).put("files", arr)
            .toString(2)
    }

    /** [currentSettings] ist der Rückfall für Einstellungen, die in der Sicherung fehlen oder ungültig sind (E3). */
    fun decode(json: String, currentSettings: AppSettings = AppSettings()): BackupData {
        val root = JSONObject(json)
        require(root.optString("app") == "CinemaSub") { "Das ist keine CinemaSub-Sicherung" }
        val version = root.optInt("version", 0)
        require(version in 1..VERSION) { "Die Sicherung stammt von einer neueren App-Version" }
        val arr = root.optJSONArray("files") ?: JSONArray()
        val entries = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { SAFE_ID.matches(it) } ?: return@mapNotNull null
            fun str(k: String) = o.optString(k).takeIf { !o.isNull(k) && it.isNotBlank() }
            fun lng(k: String) = if (o.isNull(k) || !o.has(k)) null else o.optLong(k)
            BackupEntry(
                SubtitleFile(
                    id = id,
                    name = str("name") ?: "Untertitel.srt",
                    uri = str("uri") ?: "",
                    language = str("language"),
                    offsetMs = o.optLong("offsetMs", 0).coerceIn(-3_600_000L, 3_600_000L),
                    lastPositionMs = o.optLong("lastPositionMs", 0).coerceAtLeast(0),
                    playbackSpeed = o.optDouble("playbackSpeed", 1.0).toFloat().takeIf { it in 0.25f..8f } ?: 1f,
                    fontSizePx = o.optInt("fontSizePx", 40).coerceIn(24, 80),
                    brightnessPercent = if (o.isNull("brightnessPercent") || !o.has("brightnessPercent")) null else o.optInt("brightnessPercent").coerceIn(1, 100),
                    keepScreenOn = o.optBoolean("keepScreenOn", true),
                    createdAt = o.optLong("createdAt", 0),
                    lastUsedAt = lng("lastUsedAt"),
                    tmdbId = if (o.isNull("tmdbId") || !o.has("tmdbId")) null else o.optInt("tmdbId"),
                    mediaTitle = str("mediaTitle"),
                    mediaType = str("mediaType")?.takeIf { it == "movie" || it == "tv" },
                    releaseYear = str("releaseYear"),
                    posterPath = str("posterPath")?.takeIf { it.startsWith("/") },
                    posterChecked = o.optBoolean("posterChecked", false),
                    episodeTitle = str("episodeTitle"),
                    episodeTitleChecked = o.optBoolean("episodeTitleChecked", false),
                ),
                str("contentName"),
            )
        }
        return BackupData(version, root.optLong("exportedAt", 0), entries, root.optJSONObject("settings")?.let { AppSettings.fromJson(it, currentSettings) })
    }

    /** Neuer Titel → hinzufügen; vorhandener → nur überschreiben, wenn die Sicherung neuer genutzt wurde. */
    fun decide(existing: SubtitleFile?, incoming: SubtitleFile): MergeAction = when {
        existing == null -> MergeAction.ADD
        (incoming.lastUsedAt ?: 0L) > (existing.lastUsedAt ?: 0L) -> MergeAction.UPDATE
        else -> MergeAction.SKIP
    }

    private val SAFE_ID = Regex("^[A-Za-z0-9-]{1,64}$")
}
