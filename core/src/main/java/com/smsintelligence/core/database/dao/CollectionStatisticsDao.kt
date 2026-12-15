package com.smsintelligence.core.database.dao

import androidx.room.*
import com.smsintelligence.core.database.entity.CollectionStatistics
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionStatisticsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(statistics: CollectionStatistics)

    @Query("SELECT * FROM collection_statistics WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): CollectionStatistics?

    @Query("SELECT * FROM collection_statistics ORDER BY date DESC LIMIT 30")
    fun getRecentStatistics(): Flow<List<CollectionStatistics>>

    @Query("""
        SELECT SUM(received_count) as total_received,
               SUM(retained_count) as total_retained,
               SUM(personal_excluded_count) as total_personal,
               SUM(duplicate_count) as total_duplicates,
               SUM(unknown_sender_count) as total_unknown
        FROM collection_statistics
    """)
    suspend fun getAggregateStats(): AggregateStats?

    @Query("DELETE FROM collection_statistics")
    suspend fun deleteAll()
}

data class AggregateStats(
    val total_received: Int?,
    val total_retained: Int?,
    val total_personal: Int?,
    val total_duplicates: Int?,
    val total_unknown: Int?
)