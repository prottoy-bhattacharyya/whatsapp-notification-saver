package com.notificationarchive.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.notificationarchive.data.dao.MessageDao
import com.notificationarchive.data.entity.WhatsAppMessage

/**
 * Room database for the notification archive.
 *
 * Thread-safe singleton access via [AppDatabase.getInstance].
 * The singleton pattern uses a volatile reference and a synchronized
 * block to prevent double-initialization in concurrent coroutines.
 *
 * Schema export is disabled (exportSchema = false) to avoid needing
 * a schema directory for this single-table database.
 */
@Database(
    entities = [WhatsAppMessage::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun messageDao(): MessageDao

    companion object {
        private const val DATABASE_NAME = "notification_archive.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the singleton [AppDatabase] instance, creating it on first access.
         * Safe to call from any thread or coroutine.
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                // Allow destructive migrations during development.
                // In production, provide a proper Migration object.
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
