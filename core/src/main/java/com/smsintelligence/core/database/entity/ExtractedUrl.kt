package com.smsintelligence.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "extracted_urls",
    foreignKeys = [
        ForeignKey(
            entity = SmsMessage::class,
            parentColumns = ["id"],
            childColumns = ["message_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["message_id"]),
        Index(value = ["normalized_domain"])
    ]
)
data class ExtractedUrl(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "message_id")
    val messageId: Long,

    @ColumnInfo(name = "original_url")
    val originalUrl: String,

    @ColumnInfo(name = "normalized_domain")
    val normalizedDomain: String = "",

    @ColumnInfo(name = "is_shortened")
    val isShortened: Boolean = false,

    @ColumnInfo(name = "is_ip_address")
    val isIpAddress: Boolean = false,

    @ColumnInfo(name = "extracted_at")
    val extractedAt: Long = System.currentTimeMillis()
)