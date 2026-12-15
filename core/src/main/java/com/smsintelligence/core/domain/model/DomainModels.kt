package com.smsintelligence.core.domain.model

/**
 * Domain model for dashboard statistics.
 */
data class DashboardStats(
    val totalMessages: Int = 0,
    val uniqueSenders: Int = 0,
    val organizationalSenders: Int = 0,
    val advertisingMessages: Int = 0,
    val bankingMessages: Int = 0,
    val unknownSenders: Int = 0,
    val isCollectionActive: Boolean = false,
    val todayReceived: Int = 0,
    val todayRetained: Int = 0
)

/**
 * Domain model for a sender with statistics.
 */
data class SenderInfo(
    val id: Long,
    val address: String,
    val normalizedAddress: String,
    val prefix: String,
    val type: String,
    val format: String,
    val probableOrganization: String,
    val verificationStatus: String,
    val messageCount: Int,
    val firstSeen: Long,
    val lastSeen: Long,
    val confidence: Float,
    val mainCategory: String,
    val userNotes: String
)

/**
 * Domain model for a message with sender info.
 */
data class MessageInfo(
    val id: Long,
    val senderAddress: String,
    val messageBody: String,
    val mainCategory: String,
    val subCategory: String,
    val receivedAt: Long,
    val classificationConfidence: Float,
    val containsUrl: Boolean,
    val containsOtp: Boolean,
    val senderType: String
)

/**
 * Domain model for category statistics.
 */
data class CategoryInfo(
    val name: String,
    val nameFa: String,
    val messageCount: Int,
    val isMainCategory: Boolean,
    val parentCategoryId: Long?
)