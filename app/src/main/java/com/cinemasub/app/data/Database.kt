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
import kotlinx.coroutines.flow.Flow

@Dao
interface SubtitleFileDao {
    @Query("SELECT * FROM subtitle_files ORDER BY COALESCE(lastUsedAt, createdAt) DESC")
    fun observeAll(): Flow<List<SubtitleFile>>

    @Query("SELECT * FROM subtitle_files WHERE id = :id")
    suspend fun get(id: String): SubtitleFile?

    @Query("SELECT * FROM subtitle_files WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): SubtitleFile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: SubtitleFile)

    @Update
    suspend fun update(file: SubtitleFile)

    @Delete
    suspend fun delete(file: SubtitleFile)
}

@Database(entities = [SubtitleFile::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subtitleFileDao(): SubtitleFileDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "cinemasub.db").build()
    }
}
