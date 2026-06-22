package com.notificationarchive

import android.app.Application
import com.notificationarchive.data.database.AppDatabase

/**
 * Application subclass that eagerly initializes the Room database singleton
 * so it is ready before any Activity or Service accesses it.
 */
class NotificationArchiveApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        // Eagerly touch the database instance to trigger creation on startup.
        // This avoids latency on the first write from the listener service.
        database
    }
}
