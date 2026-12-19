package com.smsintelligence.core.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import com.smsintelligence.core.engine.classifier.EngagementClassificationEngine
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine
import com.smsintelligence.core.engine.extractor.EntityExtractor
import com.smsintelligence.core.engine.privacy.PrivacyEngine
import com.smsintelligence.core.engine.sender.SenderIdentificationEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * BroadcastReceiver for incoming SMS messages.
 *
 * Processes received SMS:
 * 1. Checks if collection is enabled
 * 2. Identifies sender (personal vs organizational)
 * 3. For organizational senders: classifies, extracts entities, redacts sensitive info
 * 4. Persists to database
 *
 * Personal messages and OTP values are never stored.
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject
    lateinit var smsProcessor: SmsProcessor

    companion object {
        private val isProcessing = AtomicBoolean(false)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!isProcessing.compareAndSet(false, true)) return

        try {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages.isNullOrEmpty()) return

            // Process on background thread
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    smsProcessor.processIncomingMessages(messages)
                } finally {
                    isProcessing.set(false)
                }
            }
        } catch (e: Exception) {
            isProcessing.set(false)
        }
    }
}

/**
 * Core processor for incoming SMS messages.
 */
@Singleton
class SmsProcessor @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
    private val senderEngine: SenderIdentificationEngine,
    private val classifier: MessageClassificationEngine,
    private val engagementClassifier: EngagementClassificationEngine,
    private val entityExtractor: EntityExtractor,
    private val privacyEngine: PrivacyEngine,
    private val messageRepository: com.smsintelligence.core.data.repository.MessageRepository
) {

    /**
     * Process an array of SmsMessage objects (handles multipart).
     */
    suspend fun processIncomingMessages(messages: Array<SmsMessage>) {
        // Check if collection is enabled and the user has consented
        if (!preferencesDataStore.isCollectionEnabled()) return
        if (!preferencesDataStore.isConsentGranted()) return

        // Combine multipart messages
        val senderAddress = messages.firstOrNull()?.originatingAddress ?: return
        val fullBody = combineMultipartMessages(messages)
        val timestamp = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
        val subscriptionId = -1 // subscriptionId requires API 31+, use default for compatibility

        processMessage(
            senderAddress = senderAddress ?: return,
            messageBody = fullBody,
            timestamp = timestamp,
            subscriptionId = subscriptionId
        )
    }

    /**
     * Process a single SMS message (after multipart combining).
     */
    suspend fun processMessage(
        senderAddress: String,
        messageBody: String,
        timestamp: Long,
        subscriptionId: Int
    ) {
        // 1. Identify sender
        val senderResult = senderEngine.identify(senderAddress)

        // 2. Skip personal messages (unless user has opted to review)
        if (senderResult.isPersonal) {
            messageRepository.recordPersonalExclusion(timestamp)
            return
        }

        // 3. Redact sensitive information. As a second safety net, if the
        // entity extractor recognises OTP context in the original message but
        // the redaction engine did not, the whole body is still removed.
        val redactionResult = privacyEngine.redact(messageBody)
        val redactionMarkedOtp = redactionResult.redactionTypes.any {
            it == "OTP_CODE" || it == "OTP_MESSAGE"
        }
        val containsOtp = redactionMarkedOtp || entityExtractor.detectOtp(messageBody)
        val safeBody = if (!redactionMarkedOtp && containsOtp) {
            "[متن پیام حاوی رمز یکبار مصرف حذف شد]"
        } else {
            redactionResult.redactedText
        }

        // 4. Classify message
        val classification = classifier.classify(safeBody, senderAddress)

        // 5. Extract entities
        val entities = entityExtractor.extract(safeBody)

        // 6. Separate action-based / advertising / informational messages.
        // The original body is used because OTP messages may have their code
        // masked and would otherwise lose their action context.
        val engagementType = engagementClassifier.classify(
            message = messageBody,
            category = classification.mainCategory,
            containsOtp = containsOtp
        )

        // 7. Store in database
        messageRepository.storeMessage(
            senderAddressOriginal = senderResult.originalAddress,
            senderAddressNormalized = senderResult.normalizedAddress,
            senderPrefix = senderResult.prefix,
            senderType = senderResult.senderType,
            senderFormat = senderResult.senderFormat,
            senderConfidence = senderResult.confidenceScore,
            messageBody = safeBody,
            messageBodyHash = privacyEngine.hashMessage(safeBody),
            receivedAt = timestamp,
            subscriptionId = subscriptionId,
            mainCategory = classification.mainCategory,
            subCategory = classification.subCategory,
            classificationConfidence = classification.confidence,
            classificationMethod = classification.method,
            engagementType = engagementType,
            containsUrl = entities.containsUrl,
            containsOtp = containsOtp,
            containsPhone = entities.containsPhone,
            urls = entities.urls.map { urlData ->
                Triple(urlData.originalUrl, urlData.normalizedDomain,
                    urlData.isShortened to urlData.isIpAddress)
            }
        )
    }

    /**
     * Combine multipart SMS messages into a single body.
     */
    private fun combineMultipartMessages(messages: Array<SmsMessage>): String {
        val sb = StringBuilder()
        for (message in messages) {
            message.displayMessageBody?.let { sb.append(it) }
        }
        return sb.toString()
    }
}
