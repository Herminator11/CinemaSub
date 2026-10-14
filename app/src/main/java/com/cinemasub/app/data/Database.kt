package com.cinemasub.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtitleFileDao {
    @Query("SELECT * FROM subtitle_files ORDER BY COALESCE(lastUsedAt, createdAt) DESC")
    fun observeAll(): Flow<List<SubtitleFile>>

    @Query("SELECT * FROM subtitle_files WHERE id = :id")
    suspend fun get(id: String): SubtitleFile?

    @Query("SELECT * FROM subtitle_files WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): SubtitleFile?

    @Query("SELECT * FROM subtitle_files")
    suspend fun getAll(): List<SubtitleFile>

    @Query("SELECT * FROM subtitle_files WHERE posterChecked = 0")
    suspend fun getUnchecked(): List<SubtitleFile>

    // Gezielte Updates: ändern nur die genannten Spalten und überschreiben so keine parallel geschriebenen Werte.
    @Query(
        "UPDATE subtitle_files SET offsetMs = :offsetMs, lastPositionMs = :position, playbackSpeed = :speed, fontSizePx = :fontSize, " +
            "brightnessPercent = :brightness, keepScreenOn = :keepOn, lastUsedAt = :usedAt, lastSavedWallMs = :wallMs, wasRunning = :running WHERE id = :id",
    )
    suspend fun updatePlayerState(
        id: String, offsetMs: Long, position: Long, speed: Float, fontSize: Int, brightness: Int?, keepOn: Boolean,
        usedAt: Long?, wallMs: Long?, running: Boolean,
    )

    @Query("UPDATE subtitle_files SET lastPositionMs = 0, offsetMs = 0, playbackSpeed = 1, wasRunning = 0, lastSavedWallMs = NULL WHERE id = :id")
    suspend fun resetProgress(id: String)

    @Query("UPDATE subtitle_files SET language = :language WHERE id = :id")
    suspend fun updateLanguage(id: String, language: String?)

    @Query("UPDATE subtitle_files SET posterChecked = 1 WHERE id = :id")
    suspend fun markPosterChecked(id: String)

    /** Neue TMDB-Zuordnung; bei wechselnder Serie [resetEpisode] = true, damit der alte Folgentitel nicht stehen bleibt. */
    @Query(
        "UPDATE subtitle_files SET tmdbId = :tmdbId, mediaTitle = :title, mediaType = :type, releaseYear = :year, posterPath = :poster, " +
            "posterChecked = 1, episodeTitle = CASE WHEN :resetEpisode THEN NULL ELSE episodeTitle END, " +
            "episodeTitleChecked = CASE WHEN :resetEpisode THEN 0 ELSE episodeTitleChecked END WHERE id = :id",
    )
    suspend fun updateMatch(id: String, tmdbId: Int?, title: String?, type: String?, year: String?, poster: String?, resetEpisode: Boolean)

    @Query("UPDATE subtitle_files SET episodeTitle = :title, episodeTitleChecked = 1 WHERE id = :id")
    suspend fun setEpisodeTitle(id: String, title: String?)

    @Query("UPDATE subtitle_files SET episodeTitle = NULL, episodeTitleChecked = 0 WHERE mediaType = 'tv'")
    suspend fun resetEpisodeTitles()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: SubtitleFile)

    @Update
    suspend fun update(file: SubtitleFile)

    @Delete
    suspend fun delete(file: SubtitleFile)
}

@Database(entities = [SubtitleFile::class], version = 4, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subtitleFileDao(): SubtitleFileDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "cinemasub.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN episodeTitle TEXT")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN episodeTitleChecked INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN lastSavedWallMs INTEGER")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN wasRunning INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN tmdbId INTEGER")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN mediaTitle TEXT")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN mediaType TEXT")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN releaseYear TEXT")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN posterPath TEXT")
                db.execSQL("ALTER TABLE subtitle_files ADD COLUMN posterChecked INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
