package com.smsintelligence.core.sync

import retrofit2.http.*

/**
 * API interface for optional centralized SMS intelligence platform synchronization.
 *
 * All endpoints are optional and require explicit user consent.
 * Data sent excludes personal information and raw private message content.
 */
interface SyncApiService {

    /**
     * Submit a batch of sender intelligence records.
     */
    @POST("api/v1/sms/senders/batch")
    suspend fun submitSenderBatch(
        @Body senders: List<SenderSyncDto>
    ): SyncResponse

    /**
     * Submit a batch of redacted message samples for classification improvement.
     */
    @POST("api/v1/sms/messages/batch")
    suspend fun submitMessageBatch(
        @Body messages: List<MessageSyncDto>
    ): SyncResponse

    /**
     * Fetch updated classification rules from the server.
     */
    @GET("api/v1/sms/classification-rules")
    suspend fun getClassificationRules(): ClassificationRulesResponse

    /**
     * Fetch updated category definitions.
     */
    @GET("api/v1/sms/categories")
    suspend fun getCategories(): CategoriesResponse

    /**
     * Submit user feedback/corrections on sender classification.
     */
    @POST("api/v1/sms/sender-feedback")
    suspend fun submitSenderFeedback(
        @Body feedback: SenderFeedbackDto
    ): SyncResponse

    /**
     * Request deletion of previously synced data.
     */
    @POST("api/v1/sms/delete-request")
    suspend fun requestDataDeletion(
        @Body request: DeletionRequestDto
    ): SyncResponse
}

data class SenderSyncDto(
    val senderAddressNormalized: String,
    val senderType: String,
    val senderFormat: String,
    val prefix: String,
    val probableOrganization: String,
    val confidenceScore: Float,
    val totalMessageCount: Int,
    val categoryDistribution: String,
    val lastSeenAt: Long
)

data class MessageSyncDto(
    val redactedBody: String,
    val mainCategory: String,
    val subCategory: String,
    val senderPrefix: String,
    val containsUrl: Boolean,
    val containsOtp: Boolean,
    val classificationConfidence: Float
)

data class SyncResponse(
    val success: Boolean,
    val message: String = "",
    val serverTimestamp: Long = 0
)

data class ClassificationRulesResponse(
    val success: Boolean,
    val rules: List<ClassificationRule> = emptyList(),
    val version: Int = 0
)

data class ClassificationRule(
    val id: Long,
    val category: String,
    val subCategory: String,
    val keywords: List<String>,
    val priority: Int,
    val isEnabled: Boolean
)

data class CategoriesResponse(
    val success: Boolean,
    val categories: List<CategoryDto> = emptyList()
)

data class CategoryDto(
    val id: Long,
    val name: String,
    val nameFa: String,
    val parentCategoryId: Long?,
    val keywords: List<String>,
    val priority: Int
)

data class SenderFeedbackDto(
    val senderAddressNormalized: String,
    val suggestedType: String?,
    val suggestedOrganization: String?,
    val notes: String?
)

data class DeletionRequestDto(
    val deviceId: String,
    val reason: String = "USER_REQUESTED"
)