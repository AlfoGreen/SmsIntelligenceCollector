package com.smsintelligence.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing a unique SMS sender.
 * Tracks aggregated statistics about organizational and service senders.
 */
@Entity(
    tableName = "sms_senders",
    indices = [
        Index(value = ["sender_address_normalized"], unique = true),
        Index(value = ["sender_type"]),
        Index(value = ["prefix"]),
        Index(value = ["verification_status"])
    ]
)
data class SmsSender(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "sender_address_original")
    val senderAddressOriginal: String,

    @ColumnInfo(name = "sender_address_normalized")
    val senderAddressNormalized: String,

    @ColumnInfo(name = "prefix")
    val prefix: String = "",

    @ColumnInfo(name = "sender_type")
    val senderType: String = SenderType.UNKNOWN,

    @ColumnInfo(name = "sender_format")
    val senderFormat: String = SenderFormat.UNKNOWN,

    @ColumnInfo(name = "probable_provider")
    val probableProvider: String = "",

    @ColumnInfo(name = "probable_organization")
    val probableOrganization: String = "",

    @ColumnInfo(name = "verification_status")
    val verificationStatus: String = VerificationStatus.UNVERIFIED,

    @ColumnInfo(name = "first_seen_at")
    val firstSeenAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "last_seen_at")
    val lastSeenAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "total_message_count")
    val totalMessageCount: Int = 0,

    @ColumnInfo(name = "unique_message_count")
    val uniqueMessageCount: Int = 0,

    @ColumnInfo(name = "category_distribution")
    val categoryDistribution: String = "{}",

    @ColumnInfo(name = "confidence_score")
    val confidenceScore: Float = 0.0f,

    @ColumnInfo(name = "user_notes")
    val userNotes: String = "",

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

object SenderType {
    const val PERSONAL = "PERSONAL"
    const val ORGANIZATIONAL_NUMERIC = "ORGANIZATIONAL_NUMERIC"
    const val SHORT_CODE = "SHORT_CODE"
    const val FIXED_LINE = "FIXED_LINE"
    const val ALPHANUMERIC = "ALPHANUMERIC"
    const val UNKNOWN = "UNKNOWN"
}

object SenderFormat {
    const val MOBILE_IRAN = "MOBILE_IRAN"
    const val MOBILE_INTERNATIONAL = "MOBILE_INTERNATIONAL"
    const val NUMERIC_1000 = "NUMERIC_1000"
    const val NUMERIC_2000 = "NUMERIC_2000"
    const val NUMERIC_3000 = "NUMERIC_3000"
    const val NUMERIC_5000 = "NUMERIC_5000"
    const val NUMERIC_9000 = "NUMERIC_9000"
    const val NUMERIC_OTHER = "NUMERIC_OTHER"
    const val SHORT_CODE = "SHORT_CODE"
    const val ALPHANUMERIC = "ALPHANUMERIC"
    const val FIXED_LINE = "FIXED_LINE"
    const val UNKNOWN = "UNKNOWN"
}

object VerificationStatus {
    const val VERIFIED = "VERIFIED"
    const val UNVERIFIED = "UNVERIFIED"
    const val REVIEWED = "REVIEWED"
    const val CORRECTED = "CORRECTED"
}