package com.notificationarchive.data.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.notificationarchive.data.entity.WhatsAppMessage
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [WhatsAppMessage].
 *
 * Paging queries return [PagingSource] so the UI can load data incrementally
 * without loading the entire table into memory.
 * Non-paging queries still return [Flow] for reactive count updates.
 */
@Dao
interface MessageDao {

    /**
     * Insert a single message. If a message with the same primary key
     * already exists the insert is silently ignored. This is a safety net;
     * the de-duplication hash in [com.notificationarchive.service.WhatsAppNotificationListener]
     * prevents duplicates from reaching this layer in the first place.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: WhatsAppMessage)

    /**
     * Bulk insert for batched writes. Uses IGNORE conflict strategy.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(messages: List<WhatsAppMessage>)

    /**
     * Paginated query for all messages, newest first.
     * Returns a PagingSource that Room auto-generates — the UI loads
     * pages on demand via PagingDataAdapter.
     */
    @Query("SELECT * FROM whatsapp_messages ORDER BY timestamp DESC")
    fun getAllMessagesPaged(): PagingSource<Int, WhatsAppMessage>

    /**
     * Paginated search by sender name or message body.
     * Uses LIKE with wildcards for partial matching.
     */
    @Query("SELECT * FROM whatsapp_messages WHERE senderName LIKE '%' || :query || '%' OR messageText LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchMessagesPaged(query: String): PagingSource<Int, WhatsAppMessage>

    /**
     * Count of total captured messages (reactive).
     */
    @Query("SELECT COUNT(*) FROM whatsapp_messages")
    fun getMessageCount(): Flow<Int>

    /**
     * Count of messages matching a search query.
     */
    @Query("SELECT COUNT(*) FROM whatsapp_messages WHERE senderName LIKE '%' || :query || '%' OR messageText LIKE '%' || :query || '%'")
    fun getSearchMessageCount(query: String): Flow<Int>

    /**
     * Get all distinct sender names for the contact filter picker (one-shot).
     */
    @Query("SELECT DISTINCT senderName FROM whatsapp_messages ORDER BY senderName ASC")
    suspend fun getDistinctSendersOneShot(): List<String>

    /**
     * Paginated query filtered to specific senders.
     */
    @Query("SELECT * FROM whatsapp_messages WHERE senderName IN (:senders) ORDER BY timestamp DESC")
    fun getMessagesBySendersPaged(senders: List<String>): PagingSource<Int, WhatsAppMessage>

    /**
     * Paginated search filtered to specific senders.
     */
    @Query("SELECT * FROM whatsapp_messages WHERE senderName IN (:senders) AND (senderName LIKE '%' || :query || '%' OR messageText LIKE '%' || :query || '%') ORDER BY timestamp DESC")
    fun searchMessagesBySendersPaged(query: String, senders: List<String>): PagingSource<Int, WhatsAppMessage>

    /**
     * Count of messages from specific senders.
     */
    @Query("SELECT COUNT(*) FROM whatsapp_messages WHERE senderName IN (:senders)")
    fun getMessageCountBySenders(senders: List<String>): Flow<Int>

    /**
     * Count of messages from specific senders matching a search query.
     */
    @Query("SELECT COUNT(*) FROM whatsapp_messages WHERE senderName IN (:senders) AND (senderName LIKE '%' || :query || '%' OR messageText LIKE '%' || :query || '%')")
    fun getSearchMessageCountBySenders(query: String, senders: List<String>): Flow<Int>
}
