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
