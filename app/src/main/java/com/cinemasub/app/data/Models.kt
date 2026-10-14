package com.cinemasub.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

data class SubtitleEntry(
    val id: Int,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String,
)

@Entity(tableName = "subtitle_files")
data class SubtitleFile(
    @PrimaryKey val id: String,
    val name: String,
    val uri: String,
    val language: String?,
    val offsetMs: Long = 0,
    val lastPositionMs: Long = 0,
    val playbackSpeed: Float = 1f,
    val fontSizePx: Int = 40,
    val brightnessPercent: Int? = null,
    val keepScreenOn: Boolean = true,
    val createdAt: Long,
    val lastUsedAt: Long? = null,
    // TMDB-Zuordnung (Poster) – null, solange nichts gefunden wurde.
    val tmdbId: Int? = null,
    val mediaTitle: String? = null,
    val mediaType: String? = null, // "movie" | "tv"
    val releaseYear: String? = null,
    val posterPath: String? = null,
    @ColumnInfo(defaultValue = "0") val posterChecked: Boolean = false,
    // Wiederherstellung nach Beenden der App: lief die Uhr beim letzten Speichern, und wann (Wanduhr)?
    val lastSavedWallMs: Long? = null,
    @ColumnInfo(defaultValue = "0") val wasRunning: Boolean = false,
    // Folgentitel von TMDB (nur Serien); episodeTitleChecked verhindert wiederholte Abfragen ohne Ergebnis.
    val episodeTitle: String? = null,
    @ColumnInfo(defaultValue = "0") val episodeTitleChecked: Boolean = false,
)
