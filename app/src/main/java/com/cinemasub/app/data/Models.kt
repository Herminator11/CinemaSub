package com.cinemasub.app.data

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
)
