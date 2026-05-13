package com.jrl755.skullsword.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database for on-device history persistence.
 *
 * v1 schema (version 1) uses `fallbackToDestructiveMigration`. This
 * is a named decision: any future @Entity field addition requires
 * either (a) writing a proper Migration or (b) consciously deciding
 * that destroying user history on schema bump is acceptable. Both
 * choices must be made explicitly.
 */
@Database(entities = [HistoryEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {

    abstract fun historyDao(): HistoryDao

    companion object {
        private const val DB_NAME = "skullsword.db"

        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
