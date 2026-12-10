package com.example.data

import android.content.Context
import com.example.data.local.StreamLogDatabase
import com.example.data.local.WatchEntryDao
import com.example.data.local.WatchEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WatchHistoryRepository(
    private val dao: WatchEntryDao
) {
    val allEntries: Flow<List<WatchEntryEntity>> = dao.observeAllEntries()

    suspend fun restoreEntry(entry: WatchEntryEntity): Long = withContext(Dispatchers.IO) {
        dao.insertEntry(entry)
    }

    suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    companion object {
        fun create(context: Context): WatchHistoryRepository {
            val db = StreamLogDatabase.getInstance(context)
            return WatchHistoryRepository(db.watchEntryDao())
        }
    }
}
