package com.notificationarchive.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a single intercepted WhatsApp message.
 *
 * Each row stores one discrete message extracted from a notification bundle.
 * The [timestamp] is the message creation time extracted from the notification's
 * MessagingStyle, NOT the time the notification was received by this app.
 *
 * An index on [senderName] accelerates per-sender lookup queries.
 */
@Entity(
    tableName = "whatsapp_messages",
    indices = [Index(value = ["senderName"])]
)
data class WhatsAppMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Display name or phone number of the message sender. */
    val senderName: String,

    /** The raw text payload of the WhatsApp message. */
    val messageText: String,

    /**
     * Message creation epoch millis extracted from the notification's
     * MessagingStyle timestamp. Falls back to System.currentTimeMillis()
     * if the notification did not carry a timestamp.
     */
    val timestamp: Long,

    /**
     * Ingestion epoch millis — when this record was written to the database.
     * Useful for debugging notification latency.
     */
    val ingestedAt: Long = System.currentTimeMillis()
)
