package com.cinemasub.data

import android.content.Context
import android.net.Uri
import com.cinemasub.parser.SrtParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SubtitleRepository(private val context: Context) {
    private val dao = CinemaSubDatabase.get(context).subtitleDao()
    val files: Flow<List<SubtitleFileEntity>> = dao.observeFiles()

    suspend fun import(uri: Uri): Result<SubtitleFileEntity> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Die Untertiteldatei konnte nicht gelesen werden.")
            val parsed = SrtParser.parse(text)
            require(parsed.isNotEmpty()) { "Keine gültigen SRT-Untertitel gefunden." }
            val name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Untertitel.srt" } ?: "Untertitel.srt"
            val file = SubtitleFileEntity(name = name, uri = uri.toString())
            dao.insertImported(file, parsed.mapIndexed { index, item ->
                SubtitleEntryEntity(fileId = file.id, sequence = index + 1, startTimeMs = item.startTimeMs, endTimeMs = item.endTimeMs, text = item.text)
            })
            file
        }
    }

    suspend fun load(id: String): Pair<SubtitleFileEntity, List<SubtitleEntryEntity>>? = withContext(Dispatchers.IO) {
        dao.file(id)?.let { it to dao.entries(id) }
    }

    suspend fun save(file: SubtitleFileEntity) = withContext(Dispatchers.IO) { dao.insertFile(file) }
    suspend fun delete(id: String) = withContext(Dispatchers.IO) { dao.deleteFile(id) }
}
