package com.smsintelligence.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sender_organization_mappings",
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
        Index(value = ["organization_name"]),
        Index(value = ["verification_status"])
    ]
)
data class SenderOrganizationMapping(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "sender_id")
    val senderId: Long,

    @ColumnInfo(name = "organization_name")
    val organizationName: String,

    @ColumnInfo(name = "brand_name")
    val brandName: String = "",

    @ColumnInfo(name = "relationship_type")
    val relationshipType: String = RelationshipType.PROBABLE,

    @ColumnInfo(name = "confidence_score")
    val confidenceScore: Float = 0.0f,

    @ColumnInfo(name = "evidence_source")
    val evidenceSource: String = "",

    @ColumnInfo(name = "verification_status")
    val verificationStatus: String = VerificationStatus.UNVERIFIED,

    @ColumnInfo(name = "valid_from")
    val validFrom: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "valid_until")
    val validUntil: Long? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

object RelationshipType {
    const val CONFIRMED = "CONFIRMED"
    const val PROBABLE = "PROBABLE"
    const val POSSIBLE = "POSSIBLE"
    const val USER_ASSIGNED = "USER_ASSIGNED"
}