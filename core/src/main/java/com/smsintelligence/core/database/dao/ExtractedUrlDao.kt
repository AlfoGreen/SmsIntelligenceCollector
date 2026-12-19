package com.smsintelligence.core.database.dao

import androidx.room.*
import com.smsintelligence.core.database.entity.ExtractedUrl
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtractedUrlDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(url: ExtractedUrl): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(urls: List<ExtractedUrl>): List<Long>

    @Query("SELECT * FROM extracted_urls WHERE message_id = :messageId")
    suspend fun getUrlsByMessageId(messageId: Long): List<ExtractedUrl>

    @Query("SELECT * FROM extracted_urls ORDER BY message_id, id")
    suspend fun getAllUrlsOnce(): List<ExtractedUrl>

    @Query("SELECT eu.* FROM extracted_urls eu INNER JOIN sms_messages m ON eu.message_id = m.id WHERE m.sender_id = :senderId")
    suspend fun getUrlsBySenderId(senderId: Long): List<ExtractedUrl>

    @Query("""
        SELECT normalized_domain, COUNT(*) as cnt 
        FROM extracted_urls 
        GROUP BY normalized_domain 
        ORDER BY cnt DESC 
        LIMIT :limit
    """)
    fun getTopDomains(limit: Int = 50): Flow<List<DomainCount>>

    @Query("DELETE FROM extracted_urls")
    suspend fun deleteAll()
}

data class DomainCount(
    val normalized_domain: String,
    val cnt: Int
)
