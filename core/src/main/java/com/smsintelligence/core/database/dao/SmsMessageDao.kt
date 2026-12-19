package com.smsintelligence.core.database.dao

import androidx.room.*
import com.smsintelligence.core.database.entity.SmsMessage
import com.smsintelligence.core.domain.model.SenderEngagementCount
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsMessageDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(message: SmsMessage): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(messages: List<SmsMessage>): List<Long>

    @Update
    suspend fun update(message: SmsMessage)

    @Delete
    suspend fun delete(message: SmsMessage)

    @Query("SELECT * FROM sms_messages WHERE id = :id")
    suspend fun getById(id: Long): SmsMessage?

    @Query("SELECT * FROM sms_messages ORDER BY received_at DESC")
    fun getAllMessages(): Flow<List<SmsMessage>>

    /** One-shot variant used by the export engine (Flow collection is not needed there). */
    @Query("SELECT * FROM sms_messages ORDER BY received_at ASC, id ASC")
    suspend fun getAllMessagesOnce(): List<SmsMessage>

    @Query("SELECT * FROM sms_messages WHERE sender_id = :senderId ORDER BY received_at DESC")
    fun getMessagesBySender(senderId: Long): Flow<List<SmsMessage>>

    @Query("""
        SELECT * FROM sms_messages 
        WHERE main_category = :category 
        ORDER BY received_at DESC
    """)
    fun getMessagesByCategory(category: String): Flow<List<SmsMessage>>

    @Query("""
        SELECT * FROM sms_messages 
        WHERE received_at BETWEEN :startTime AND :endTime 
        ORDER BY received_at DESC
    """)
    fun getMessagesByDateRange(startTime: Long, endTime: Long): Flow<List<SmsMessage>>

    @Query("SELECT * FROM sms_messages WHERE contains_url = 1 ORDER BY received_at DESC")
    fun getMessagesWithUrl(): Flow<List<SmsMessage>>

    @Query("SELECT COUNT(*) FROM sms_messages")
    fun getTotalCount(): Flow<Int>

    @Query("""
        SELECT sender_id AS senderId,
               engagement_type AS engagementType,
               COUNT(*) AS count
        FROM sms_messages
        GROUP BY sender_id, engagement_type
    """)
    fun getEngagementCountsBySender(): Flow<List<SenderEngagementCount>>

    @Query("SELECT COUNT(*) FROM sms_messages")
    suspend fun countMessages(): Int

    @Query("SELECT COUNT(*) FROM sms_messages WHERE main_category = :category")
    fun getCountByCategory(category: String): Flow<Int>

    @Query("SELECT COUNT(DISTINCT sender_id) FROM sms_messages")
    fun getUniqueSenderCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM sms_messages 
        WHERE received_at BETWEEN :startTime AND :endTime
    """)
    fun getCountByDateRange(startTime: Long, endTime: Long): Flow<Int>

    @Query("""
        SELECT * FROM sms_messages 
        WHERE sender_id = :senderId 
        AND received_at = :receivedAt 
        AND message_body_hash = :bodyHash 
        LIMIT 1
    """)
    suspend fun findDuplicate(
        senderId: Long,
        receivedAt: Long,
        bodyHash: String
    ): SmsMessage?

    @Query("""
        SELECT * FROM sms_messages 
        WHERE main_category = 'UNKNOWN' OR main_category = 'Unclassified'
        ORDER BY received_at DESC
    """)
    fun getUnclassifiedMessages(): Flow<List<SmsMessage>>

    @Query("DELETE FROM sms_messages WHERE received_at < :before")
    suspend fun deleteMessagesOlderThan(before: Long): Int

    @Query("DELETE FROM sms_messages")
    suspend fun deleteAll()

    @Query("""
        SELECT main_category, COUNT(*) as cnt 
        FROM sms_messages 
        GROUP BY main_category 
        ORDER BY cnt DESC
    """)
    fun getCategoryDistribution(): Flow<List<CategoryCount>>

    @Query("""
        SELECT main_category, COUNT(*) as cnt
        FROM sms_messages
        GROUP BY main_category
        ORDER BY cnt DESC
    """)
    suspend fun getCategoryDistributionOnce(): List<CategoryCount>

    @Query("""
        SELECT s.sender_address_normalized, COUNT(*) as cnt 
        FROM sms_messages m 
        INNER JOIN sms_senders s ON m.sender_id = s.id 
        GROUP BY m.sender_id 
        ORDER BY cnt DESC 
        LIMIT :limit
    """)
    fun getTopSenders(limit: Int = 20): Flow<List<SenderMessageCount>>

    @Query("""
        SELECT strftime('%Y-%m-%d', received_at / 1000, 'unixepoch') as day, 
               COUNT(*) as cnt 
        FROM sms_messages 
        GROUP BY day 
        ORDER BY day DESC 
        LIMIT 30
    """)
    fun getDailyCounts(): Flow<List<DailyCount>>

    @Query("SELECT COUNT(*) FROM sms_messages WHERE main_category = 'Banking' OR main_category = 'بانکی'")
    fun getBankingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_messages WHERE main_category = 'Advertising' OR main_category = 'تبلیغاتی'")
    fun getAdvertisingCount(): Flow<Int>
}

data class CategoryCount(
    val main_category: String,
    val cnt: Int
)

data class SenderMessageCount(
    val sender_address_normalized: String,
    val cnt: Int
)

data class DailyCount(
    val day: String,
    val cnt: Int
)
