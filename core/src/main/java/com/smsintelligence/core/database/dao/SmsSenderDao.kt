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
}

data class SenderTypeCount(
    val sender_type: String,
    val cnt: Int
)