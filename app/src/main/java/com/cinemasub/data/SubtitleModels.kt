package com.cinemasub.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "subtitle_files")
data class SubtitleFileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val uri: String,
    val language: String? = null,
    val offsetMs: Long = 0,
    val lastPositionMs: Long = 0,
    val playbackSpeed: Float = 1f,
    val fontSizeSp: Int = 48,
    val brightnessPercent: Int? = 20,
    val keepScreenOn: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long? = null
)

@Entity(
    tableName = "subtitle_entries",
    foreignKeys = [ForeignKey(
        entity = SubtitleFileEntity::class,
        parentColumns = ["id"],
        childColumns = ["fileId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("fileId"), Index(value = ["fileId", "startTimeMs"])]
)
data class SubtitleEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileId: String,
    val sequence: Int,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String
)
