package com.smsintelligence.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.smsintelligence.core.domain.model.EngagementType

/**
 * Entity representing a collected SMS message.
 * Only organizational/service messages are stored; personal messages are excluded.
 */
@Entity(
    tableName = "sms_messages",
    foreignKeys = [
        ForeignKey(
            entity = SmsSender::class,
            parentColumns = ["id"],
            childColumns = ["sender_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sender_id"]),
        Index(value = ["received_at"]),
        Index(value = ["main_category"]),
        Index(value = ["message_body_hash"]),
        Index(value = ["sender_id", "received_at", "message_body_hash"], unique = true)
    ]
)
data class SmsMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "sender_id")
    val senderId: Long,

    @ColumnInfo(name = "sender_address_original")
    val senderAddressOriginal: String,

    @ColumnInfo(name = "sender_address_normalized")
    val senderAddressNormalized: String,

    @ColumnInfo(name = "message_body")
    val messageBody: String,

    @ColumnInfo(name = "message_body_hash")
    val messageBodyHash: String,

    @ColumnInfo(name = "received_at")
    val receivedAt: Long,

    @ColumnInfo(name = "subscription_id")
    val subscriptionId: Int = -1,

    @ColumnInfo(name = "main_category")
    val mainCategory: String,

    @ColumnInfo(name = "sub_category")
    val subCategory: String = "",

    @ColumnInfo(name = "classification_confidence")
    val classificationConfidence: Float = 0.0f,

    @ColumnInfo(name = "classification_method")
    val classificationMethod: String = "RULE_BASED",

    @ColumnInfo(name = "contains_url")
    val containsUrl: Boolean = false,

    @ColumnInfo(name = "contains_otp")
    val containsOtp: Boolean = false,

    @ColumnInfo(name = "contains_phone")
    val containsPhone: Boolean = false,

    @ColumnInfo(name = "engagement_type", defaultValue = "'UNKNOWN'")
    val engagementType: String = EngagementType.UNKNOWN,

    @ColumnInfo(name = "collection_source")
    val collectionSource: String = "AUTO",

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)