package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchEntryDao {
    @Query("SELECT * FROM watch_entries ORDER BY watchedAtMillis DESC")
    fun observeAllEntries(): Flow<List<WatchEntryEntity>>

    @Query("SELECT * FROM watch_entries ORDER BY watchedAtMillis DESC")
    suspend fun getAllSnapshot(): List<WatchEntryEntity>

    @Query(
        "SELECT * FROM watch_entries WHERE LOWER(title) = LOWER(:title) AND platform = :platform ORDER BY watchedAtMillis DESC LIMIT 1"
    )
    suspend fun findLatestMatch(title: String, platform: String): WatchEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: WatchEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: WatchEntryEntity)

    @Query("DELETE FROM watch_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM watch_entries")
    suspend fun clearAll()
}
