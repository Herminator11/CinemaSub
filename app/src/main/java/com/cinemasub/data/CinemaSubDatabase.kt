package com.cinemasub.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtitleDao {
    @Query("SELECT * FROM subtitle_files ORDER BY lastUsedAt DESC, createdAt DESC")
    fun observeFiles(): Flow<List<SubtitleFileEntity>>

    @Query("SELECT * FROM subtitle_files WHERE id = :id")
    suspend fun file(id: String): SubtitleFileEntity?

    @Query("SELECT * FROM subtitle_entries WHERE fileId = :fileId ORDER BY sequence")
    suspend fun entries(fileId: String): List<SubtitleEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: SubtitleFileEntity)

    @Insert
    suspend fun insertEntries(entries: List<SubtitleEntryEntity>)

    @Query("DELETE FROM subtitle_files WHERE id = :id")
    suspend fun deleteFile(id: String)

    @Transaction
    suspend fun insertImported(file: SubtitleFileEntity, entries: List<SubtitleEntryEntity>) {
        insertFile(file)
        insertEntries(entries)
    }
}

@Database(entities = [SubtitleFileEntity::class, SubtitleEntryEntity::class], version = 1, exportSchema = false)
abstract class CinemaSubDatabase : RoomDatabase() {
    abstract fun subtitleDao(): SubtitleDao

    companion object {
        @Volatile private var instance: CinemaSubDatabase? = null
        fun get(context: Context): CinemaSubDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, CinemaSubDatabase::class.java, "cinemasub.db")
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
