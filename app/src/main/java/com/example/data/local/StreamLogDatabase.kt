package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WatchEntryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class StreamLogDatabase : RoomDatabase() {
    abstract fun watchEntryDao(): WatchEntryDao

    companion object {
        @Volatile
        private var INSTANCE: StreamLogDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN thumbnailUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN sourcePackage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN sourceAppName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN sourceTypeLabel TEXT NOT NULL DEFAULT 'App'")
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN siteDomain TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN watchedSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE watch_entries ADD COLUMN totalSeconds INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): StreamLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StreamLogDatabase::class.java,
                    "streamlog_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
