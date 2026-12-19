package com.smsintelligence.core.engine

import android.content.Context
import android.provider.Telephony
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import com.smsintelligence.core.database.dao.SmsMessageDao
import com.smsintelligence.core.database.dao.SmsSenderDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the SMS inbox that already exists on the device and feeds every
 * message through the same pipeline used for newly received SMS.
 *
 * Personal senders are still excluded by [SmsProcessor] and OTP messages are
 * replaced by a placeholder by the privacy engine, exactly like live messages.
 */
@Singleton
class SmsHistoryImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val smsProcessor: SmsProcessor,
    private val smsMessageDao: SmsMessageDao,
    private val smsSenderDao: SmsSenderDao,
    private val preferencesDataStore: PreferencesDataStore
) {

    data class ImportResult(
        val scanned: Int,
        val stored: Int,
        val failed: Int,
        val error: String? = null
    )

    suspend fun importInbox(): ImportResult = withContext(Dispatchers.IO) {
        if (!preferencesDataStore.isConsentGranted()) {
            return@withContext ImportResult(0, 0, 0, "CONSENT_REQUIRED")
        }

        // Repair counters that older builds inflated by counting duplicate
        // rows on every re-import (the senders list showed up to 2x counts).
        smsSenderDao.recalculateAllStatistics(System.currentTimeMillis())

        val before = smsMessageDao.countMessages()
        var scanned = 0
        var failed = 0
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} ASC"
            )?.use { cursor ->
                val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

                while (cursor.moveToNext()) {
                    val address = cursor.getString(addressIndex)?.trim().orEmpty()
                    val body = cursor.getString(bodyIndex)
                    val date = cursor.getLong(dateIndex)
                    if (address.isEmpty() || body.isNullOrEmpty()) {
                        failed++
                        continue
                    }
                    scanned++
                    try {
                        smsProcessor.processMessage(address, body, date, subscriptionId = -1)
                    } catch (e: Exception) {
                        failed++
                    }
                }
            }
        } catch (e: SecurityException) {
            return@withContext ImportResult(0, 0, 0, "PERMISSION_DENIED")
        } catch (e: Exception) {
            return@withContext ImportResult(scanned, 0, failed, e.message ?: "ERROR")
        }

        smsSenderDao.recalculateAllStatistics(System.currentTimeMillis())
        val after = smsMessageDao.countMessages()
        ImportResult(
            scanned = scanned,
            stored = (after - before).coerceAtLeast(0),
            failed = failed
        )
    }
}
