package com.mylegacy.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [LegacyEntry::class, LegacyDocument::class],
    version = 2,
    exportSchema = false
)
abstract class LegacyDatabase : RoomDatabase() {
    abstract fun legacyDao(): LegacyDao
    abstract fun documentDao(): LegacyDocumentDao

    companion object {
        @Volatile private var INSTANCE: LegacyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS legacy_documents (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerUid TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        category TEXT NOT NULL,
                        localUri TEXT NOT NULL,
                        importedAt INTEGER NOT NULL,
                        cloudPath TEXT,
                        cloudUrl TEXT,
                        uploadState TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun get(context: Context): LegacyDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LegacyDatabase::class.java,
                    "my-legacy.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}
