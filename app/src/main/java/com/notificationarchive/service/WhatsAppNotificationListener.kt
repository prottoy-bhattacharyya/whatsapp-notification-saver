package com.notificationarchive.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import com.notificationarchive.NotificationArchiveApp
import com.notificationarchive.data.entity.WhatsAppMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.security.MessageDigest

/**
 * Core notification interception pipeline.
 *
 * Lifecycle:
 *   1. The system binds to this service once the user grants Notification Access.
 *   2. [onListenerConnected] is called — we promote to foreground here to
 *      guarantee the OS won't kill us under memory pressure.
 *   3. [onNotificationPosted] fires for every notification update from every app.
 *      We filter to WhatsApp only, parse bundled messages via MessagingStyle,
 *      de-duplicate via a rolling hash cache, and persist to Room on IO threads.
 *
 * Edge-case notes:
 *   - WhatsApp may fire [onNotificationPosted] many times for the same notification
 *     id as the user reads / the preview updates. The de-duplication cache prevents
 *     duplicate rows.
 *   - A single notification may bundle N messages from the same sender. We extract
 *     each discrete message via MessagingStyle.
 *   - When the user swipes away the notification, [onNotificationRemoved] is called.
 *     We do NOT delete the archived data — the whole point is persistence.
 */
class WhatsAppNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "WANotificationListener"
        private const val WHATSAPP_PACKAGE = "com.whatsapp"
        private const val CHANNEL_ID = "notification_save_service"
        private const val FOREGROUND_NOTIFICATION_ID = 9999

        /** Maximum entries kept in the de-duplication cache. */
        private const val CACHE_MAX_SIZE = 500
    }

    /**
     * Coroutine scope tied to the service lifecycle. Cancelled in [onDestroy].
     * SupervisorJob ensures one failed insert doesn't cancel sibling coroutines.
     */
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Rolling set of message hashes used for de-duplication.
     * Hash = SHA-256(senderName + messageText + timestamp).
     * Old entries are evicted when the set exceeds [CACHE_MAX_SIZE].
     * All access is wrapped in synchronized blocks for compound atomicity.
     */
    private val seenHashes = LinkedHashSet<String>()

    /**
     * Semaphore to bound concurrent database writes.
     * Prevents unbounded coroutine pile-up when WhatsApp fires many rapid updates.
     */
    private val dbSemaphore = Semaphore(4)

    /**
     * Thread-local MessageDigest to avoid re-creating it on every hash call.
     * MessageDigest is not thread-safe, so we use ThreadLocal.
     */
    private val digestThreadLocal = ThreadLocal.withInitial { MessageDigest.getInstance("SHA-256") }

    // ──────────────────────────────────────────────────────────────────
    // Service lifecycle
    // ──────────────────────────────────────────────────────────────────

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i(TAG, "NotificationListener connected — promoting to foreground")
        startForegroundService()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
        Log.i(TAG, "NotificationListener destroyed")
    }

    // ──────────────────────────────────────────────────────────────────
    // Foreground service setup
    // ──────────────────────────────────────────────────────────────────

    /**
     * Promotes this service to foreground with a persistent low-priority
     * notification. This prevents the system from killing the service
     * due to Doze mode or battery optimizations.
     */
    private fun startForegroundService() {
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("WhatsApp Monitor Active")
            .setContentText("Archiving incoming messages in the background")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .build()

        startForeground(FOREGROUND_NOTIFICATION_ID, notification)
    }

    /**
     * Creates a low-importance notification channel so the foreground
     * notification is as unobtrusive as possible.
     */
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Background Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent notification for the WhatsApp message archiver"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    // ──────────────────────────────────────────────────────────────────
    // Notification interception
    // ──────────────────────────────────────────────────────────────────

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return

        // 1. Package filtering — ignore everything except WhatsApp
        if (sbn.packageName != WHATSAPP_PACKAGE) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        // 2. Resolve sender and messages via MessagingStyle
        val messages = extractMessages(extras, notification)
        if (messages.isEmpty()) {
            Log.d(TAG, "No extractable messages in notification ${sbn.id}")
            return
        }

        // 3. De-duplicate and persist
        val dao = (application as NotificationArchiveApp).database.messageDao()
        messages.forEach { (sender, text, timestamp) ->
            val hash = computeHash(sender, text, timestamp)

            synchronized(seenHashes) {
                if (!seenHashes.add(hash)) {
                    Log.d(TAG, "Duplicate suppressed: $sender — $text")
                    return@forEach
                }
                // Evict oldest entries when cache is full
                if (seenHashes.size > CACHE_MAX_SIZE) {
                    val iterator = seenHashes.iterator()
                    repeat(50) { // evict in batches to avoid constant trimming
                        if (iterator.hasNext()) {
                            iterator.next()
                            iterator.remove()
                        }
                    }
                }
            }

            // 4. Persist off the main thread, bounded by semaphore
            serviceScope.launch {
                dbSemaphore.withPermit {
                    try {
                        val entity = WhatsAppMessage(
                            senderName = sender,
                            messageText = text,
                            timestamp = timestamp
                        )
                        dao.insert(entity)
                        Log.i(TAG, "Archived message from $sender at $timestamp")
                    } catch (e: IllegalStateException) {
                        Log.e(TAG, "Database unavailable: ${e.message}", e)
                    } catch (e: SecurityException) {
                        Log.e(TAG, "Permission denied during DB write", e)
                    } catch (e: Exception) {
                        Log.e(TAG, "Unexpected error persisting message: ${e.javaClass.simpleName}", e)
                    }
                }
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Intentionally no-op: removed notifications remain in the database
        // because the archive is the point of this application.
    }

    // ──────────────────────────────────────────────────────────────────
    // Message extraction
    // ──────────────────────────────────────────────────────────────────

    /**
     * Extracts individual messages from a notification's MessagingStyle bundle.
     *
     * WhatsApp bundles multiple unread messages from the same sender into a
     * single notification. We iterate over the historical messages array to
     * extract each discrete text + timestamp pair.
     *
     * Fallback: if MessagingStyle parsing fails (e.g. WhatsApp changes its
     * notification format), we fall back to the top-level `android.text` key.
     *
     * @return List of (senderName, messageText, timestampMillis) triples.
     */
    private fun extractMessages(
        extras: android.os.Bundle,
        notification: android.app.Notification
    ): List<Triple<String, String, Long>> {
        val results = mutableListOf<Triple<String, String, Long>>()

        try {
            // Primary path: use NotificationCompat.MessagingStyle extraction
            val messagingStyle = androidx.core.app.NotificationCompat.MessagingStyle
                .extractMessagingStyleFromNotification(notification)

            if (messagingStyle != null) {
                // The user label is typically the conversation title (sender name)
                val conversationTitle = messagingStyle.user?.name?.toString() ?: "Unknown"

                // Extract the historic messages array from the notification extras.
                // MessagingStyle.Message objects are stored under the KEY_MESSAGES bundle key.
                val messages = messagingStyle.messages
                if (messages != null && messages.isNotEmpty()) {
                    for (msg in messages) {
                        // Use conversation title as sender — WhatsApp always sets it
                        val text = msg.text?.toString() ?: continue
                        val ts = if (msg.timestamp > 0) msg.timestamp
                            else notification.`when`.takeIf { it > 0 }
                            ?: System.currentTimeMillis()

                        results.add(Triple(conversationTitle, text, ts))
                    }
                    return results
                }
            }
        } catch (e: NullPointerException) {
            Log.w(TAG, "MessagingStyle returned null fields — WhatsApp may have changed format", e)
        } catch (e: ClassCastException) {
            Log.w(TAG, "Unexpected type in notification bundle", e)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Invalid argument in MessagingStyle extraction", e)
        }

        // Fallback: read the top-level notification text directly.
        // This catches edge cases where WhatsApp uses a non-MessagingStyle layout.
        val sender = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)
            ?.toString()
            ?: "Unknown"
        val text = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)
            ?.toString()
            ?: return emptyList()
        val ts = notification.`when`.takeIf { it > 0 }
            ?: System.currentTimeMillis()

        results.add(Triple(sender, text, ts))
        return results
    }

    // ──────────────────────────────────────────────────────────────────
    // De-duplication helpers
    // ──────────────────────────────────────────────────────────────────

    /**
     * Computes a SHA-256 hash of (senderName + messageText + timestamp).
     * This produces a deterministic fingerprint for each unique message,
     * preventing the same message from being inserted multiple times when
     * WhatsApp re-fires notification updates.
     */
    private fun computeHash(sender: String, text: String, timestamp: Long): String {
        val input = "$sender|$text|$timestamp"
        val digest = digestThreadLocal.get()
        digest.reset() // Reset before reuse since MessageDigest is stateful
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
