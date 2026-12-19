package com.smsintelligence.core.database.dao

import androidx.room.*
import com.smsintelligence.core.database.entity.SmsSender
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsSenderDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(sender: SmsSender): Long

    @Update
    suspend fun update(sender: SmsSender)

    @Query("SELECT * FROM sms_senders WHERE id = :id")
    suspend fun getById(id: Long): SmsSender?

    @Query("SELECT * FROM sms_senders WHERE sender_address_normalized = :normalizedAddress LIMIT 1")
    suspend fun getByNormalizedAddress(normalizedAddress: String): SmsSender?

    @Query("SELECT * FROM sms_senders ORDER BY last_seen_at DESC")
    fun getAllSenders(): Flow<List<SmsSender>>

    /** One-shot variant used by the export engine. */
    @Query("SELECT * FROM sms_senders ORDER BY total_message_count DESC, id ASC")
    suspend fun getAllSendersOnce(): List<SmsSender>

    @Query("SELECT * FROM sms_senders WHERE sender_type = :type ORDER BY last_seen_at DESC")
    fun getSendersByType(type: String): Flow<List<SmsSender>>

    @Query("SELECT * FROM sms_senders WHERE verification_status = :status ORDER BY last_seen_at DESC")
    fun getSendersByVerificationStatus(status: String): Flow<List<SmsSender>>

    @Query("SELECT * FROM sms_senders WHERE sender_type = 'UNKNOWN' ORDER BY last_seen_at DESC")
    fun getUnknownSenders(): Flow<List<SmsSender>>

    @Query("SELECT * FROM sms_senders WHERE sender_type != 'PERSONAL' AND sender_type != 'UNKNOWN' ORDER BY last_seen_at DESC")
    fun getOrganizationalSenders(): Flow<List<SmsSender>>

    @Query("SELECT COUNT(*) FROM sms_senders")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_senders WHERE sender_type = :type")
    fun getCountByType(type: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_senders WHERE sender_type != 'PERSONAL' AND sender_type != 'UNKNOWN'")
    fun getOrganizationalCount(): Flow<Int>

    @Query("""
        SELECT sender_type, COUNT(*) as cnt 
        FROM sms_senders 
        GROUP BY sender_type
    """)
    fun getSenderTypeDistribution(): Flow<List<SenderTypeCount>>

    @Query("DELETE FROM sms_senders")
    suspend fun deleteAll()

    /**
     * Recompute the aggregate counters of one sender from the message table.
     *
     * The counters used to be incremented before deduplication, so running the
     * history import more than once inflated them. Recomputing from the
     * authoritative rows keeps the senders list in sync with the messages.
     */
    @Query("""
        UPDATE sms_senders SET
            total_message_count = (SELECT COUNT(*) FROM sms_messages m WHERE m.sender_id = sms_senders.id),
            unique_message_count = (SELECT COUNT(DISTINCT m.message_body_hash) FROM sms_messages m WHERE m.sender_id = sms_senders.id),
            first_seen_at = COALESCE((SELECT MIN(m.received_at) FROM sms_messages m WHERE m.sender_id = sms_senders.id), first_seen_at),
            last_seen_at = COALESCE((SELECT MAX(m.received_at) FROM sms_messages m WHERE m.sender_id = sms_senders.id), last_seen_at),
            updated_at = :now
        WHERE id = :senderId
    """)
    suspend fun refreshMessageStatistics(senderId: Long, now: Long)

    @Query("""
        UPDATE sms_senders SET
            total_message_count = (SELECT COUNT(*) FROM sms_messages m WHERE m.sender_id = sms_senders.id),
            unique_message_count = (SELECT COUNT(DISTINCT m.message_body_hash) FROM sms_messages m WHERE m.sender_id = sms_senders.id),
            first_seen_at = COALESCE((SELECT MIN(m.received_at) FROM sms_messages m WHERE m.sender_id = sms_senders.id), first_seen_at),
            last_seen_at = COALESCE((SELECT MAX(m.received_at) FROM sms_messages m WHERE m.sender_id = sms_senders.id), last_seen_at),
            updated_at = :now
    """)
    suspend fun recalculateAllStatistics(now: Long)
}

data class SenderTypeCount(
    val sender_type: String,
    val cnt: Int
)
