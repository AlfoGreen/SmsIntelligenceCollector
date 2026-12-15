package com.smsintelligence.core.data.repository

import com.smsintelligence.core.database.dao.*
import com.smsintelligence.core.database.entity.*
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
        containsUrl: Boolean,
        containsOtp: Boolean,
        containsPhone: Boolean,
        urls: List<Triple<String, String, Pair<Boolean, Boolean>>>
    ) {
        // 1. Get or create sender
        var sender = smsSenderDao.getByNormalizedAddress(senderAddressNormalized)
        val now = System.currentTimeMillis()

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
                totalMessageCount = 1,
                uniqueMessageCount = 1,
                verificationStatus = if (senderType == SenderType.UNKNOWN)
                    VerificationStatus.UNVERIFIED else VerificationStatus.UNVERIFIED
            )
            val senderId = smsSenderDao.insert(sender)
            sender = sender.copy(id = if (senderId > 0) senderId else {
                smsSenderDao.getByNormalizedAddress(senderAddressNormalized)?.id ?: 0
            })
        } else {
            // Update sender stats
            smsSenderDao.update(
                sender.copy(
                    lastSeenAt = receivedAt,
                    totalMessageCount = sender.totalMessageCount + 1,
                    uniqueMessageCount = if (sender.uniqueMessageCount == 0) 1
                    else sender.uniqueMessageCount + 1,
                    updatedAt = now
                )
            )
        }

        val senderId = sender.id
        if (senderId <= 0) return

        // 2. Check for duplicates
        val duplicate = smsMessageDao.findDuplicate(senderId, receivedAt, messageBodyHash)
        if (duplicate != null) {
            recordDuplicate()
            return
        }

        // 3. Insert message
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
            containsUrl = containsUrl,
            containsOtp = containsOtp,
            containsPhone = containsPhone,
            collectionSource = "AUTO"
        )
        val messageId = smsMessageDao.insert(message)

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
    suspend fun recordPersonalExclusion() {
        updateDailyStatistics(System.currentTimeMillis(), personalIncrement = 1)
    }

    /**
     * Record a duplicate message was detected and skipped.
     */
    private suspend fun recordDuplicate() {
        updateDailyStatistics(System.currentTimeMillis(), duplicateIncrement = 1)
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