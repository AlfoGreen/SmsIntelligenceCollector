package com.smsintelligence.core.data.repository

import com.smsintelligence.core.database.dao.*
import com.smsintelligence.core.database.entity.*
import com.smsintelligence.core.domain.model.EngagementType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepository @Inject constructor(
    private val smsMessageDao: SmsMessageDao,
    private val smsSenderDao: SmsSenderDao,
    private val extractedUrlDao: ExtractedUrlDao,
    private val mappingDao: SenderOrganizationMappingDao,
    private val statisticsDao: CollectionStatisticsDao
) {

    /**
     * Store a processed SMS message with all related data.
     */
    suspend fun storeMessage(
        senderAddressOriginal: String,
        senderAddressNormalized: String,
        senderPrefix: String,
        senderType: String,
        senderFormat: String,
        senderConfidence: Float,
        messageBody: String,
        messageBodyHash: String,
        receivedAt: Long,
        subscriptionId: Int,
        mainCategory: String,
        subCategory: String,
        classificationConfidence: Float,
        classificationMethod: String,
        engagementType: String = EngagementType.UNKNOWN,
        containsUrl: Boolean,
        containsOtp: Boolean,
        containsPhone: Boolean,
        urls: List<Triple<String, String, Pair<Boolean, Boolean>>>
    ) {
        val now = System.currentTimeMillis()

        // 1. Find the sender first so duplicates can be detected before any
        // counter is changed.
        var sender = smsSenderDao.getByNormalizedAddress(senderAddressNormalized)

        if (sender != null) {
            val duplicate = smsMessageDao.findDuplicate(sender.id, receivedAt, messageBodyHash)
            if (duplicate != null) {
                recordDuplicate(receivedAt)
                return
            }
        }

        if (sender == null) {
            sender = SmsSender(
                senderAddressOriginal = senderAddressOriginal,
                senderAddressNormalized = senderAddressNormalized,
                prefix = senderPrefix,
                senderType = senderType,
                senderFormat = senderFormat,
                confidenceScore = senderConfidence,
                firstSeenAt = receivedAt,
                lastSeenAt = receivedAt,
                totalMessageCount = 0,
                uniqueMessageCount = 0,
                verificationStatus = if (senderType == SenderType.UNKNOWN)
                    VerificationStatus.UNVERIFIED else VerificationStatus.UNVERIFIED
            )
            val insertedSenderId = smsSenderDao.insert(sender)
            sender = if (insertedSenderId > 0) {
                sender.copy(id = insertedSenderId)
            } else {
                smsSenderDao.getByNormalizedAddress(senderAddressNormalized)
            }
        }

        val senderId = sender?.id ?: return
        if (senderId <= 0) return

        // 2. Insert the message. The unique index is the last defence against
        // concurrent duplicates.
        val message = SmsMessage(
            senderId = senderId,
            senderAddressOriginal = senderAddressOriginal,
            senderAddressNormalized = senderAddressNormalized,
            messageBody = messageBody,
            messageBodyHash = messageBodyHash,
            receivedAt = receivedAt,
            subscriptionId = subscriptionId,
            mainCategory = mainCategory,
            subCategory = subCategory,
            classificationConfidence = classificationConfidence,
            classificationMethod = classificationMethod,
            engagementType = engagementType,
            containsUrl = containsUrl,
            containsOtp = containsOtp,
            containsPhone = containsPhone,
            collectionSource = "AUTO"
        )
        val messageId = smsMessageDao.insert(message)
        if (messageId <= 0) {
            recordDuplicate(receivedAt)
            return
        }

        // 3. Recompute the sender counters from the authoritative message rows.
        // Previously they were incremented before the duplicate check, which
        // inflated counts every time the history import was run again.
        smsSenderDao.refreshMessageStatistics(senderId, now)

        // 4. Insert URLs
        if (containsUrl && messageId > 0) {
            val urlEntities = urls.map { (originalUrl, domain, flags) ->
                ExtractedUrl(
                    messageId = messageId,
                    originalUrl = originalUrl,
                    normalizedDomain = domain,
                    isShortened = flags.first,
                    isIpAddress = flags.second
                )
            }
            if (urlEntities.isNotEmpty()) {
                extractedUrlDao.insertAll(urlEntities)
            }
        }

        // 5. Update daily statistics
        updateDailyStatistics(receivedAt, retainedIncrement = 1)
    }

    /**
     * Record that a personal message was excluded.
     */
    suspend fun recordPersonalExclusion(timestamp: Long = System.currentTimeMillis()) {
        updateDailyStatistics(timestamp, personalIncrement = 1)
    }

    /**
     * Record a duplicate message was detected and skipped.
     */
    private suspend fun recordDuplicate(timestamp: Long = System.currentTimeMillis()) {
        updateDailyStatistics(timestamp, duplicateIncrement = 1)
    }

    /**
     * Update daily collection statistics.
     */
    private suspend fun updateDailyStatistics(
        timestamp: Long,
        receivedIncrement: Int = 0,
        retainedIncrement: Int = 0,
        personalIncrement: Int = 0,
        duplicateIncrement: Int = 0
    ) {
        val dateString = getDateString(timestamp)
        val existing = statisticsDao.getByDate(dateString)

        if (existing != null) {
            statisticsDao.insert(
                existing.copy(
                    receivedCount = existing.receivedCount + receivedIncrement + retainedIncrement,
                    retainedCount = existing.retainedCount + retainedIncrement,
                    personalExcludedCount = existing.personalExcludedCount + personalIncrement,
                    duplicateCount = existing.duplicateCount + duplicateIncrement,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            statisticsDao.insert(
                CollectionStatistics(
                    date = dateString,
                    receivedCount = receivedIncrement + retainedIncrement,
                    retainedCount = retainedIncrement,
                    personalExcludedCount = personalIncrement,
                    duplicateCount = duplicateIncrement
                )
            )
        }
    }

    private fun getDateString(timestamp: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH)
        return sdf.format(java.util.Date(timestamp))
    }

    /**
     * Delete all collected data.
     */
    suspend fun deleteAllData() {
        extractedUrlDao.deleteAll()
        smsMessageDao.deleteAll()
        smsSenderDao.deleteAll()
        mappingDao.deleteAll()
        statisticsDao.deleteAll()
    }

    /**
     * Delete messages older than retention period.
     */
    suspend fun deleteOldMessages(retentionDays: Int) {
        if (retentionDays <= 0) return
        val cutoff = System.currentTimeMillis() - (retentionDays.toLong() * 24 * 60 * 60 * 1000)
        smsMessageDao.deleteMessagesOlderThan(cutoff)
    }
}
