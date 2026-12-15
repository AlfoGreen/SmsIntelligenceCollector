package com.smsintelligence.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "collection_statistics")
data class CollectionStatistics(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "date")
    val date: String, // YYYY-MM-DD format

    @ColumnInfo(name = "received_count")
    val receivedCount: Int = 0,

    @ColumnInfo(name = "retained_count")
    val retainedCount: Int = 0,

    @ColumnInfo(name = "personal_excluded_count")
    val personalExcludedCount: Int = 0,

    @ColumnInfo(name = "duplicate_count")
    val duplicateCount: Int = 0,

    @ColumnInfo(name = "unknown_sender_count")
    val unknownSenderCount: Int = 0,

    @ColumnInfo(name = "classified_count")
    val classifiedCount: Int = 0,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)