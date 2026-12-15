package com.smsintelligence.collector.database

import com.smsintelligence.core.database.entity.*
import org.junit.Assert.*
import org.junit.Test

/**
 * Tests for database entity models and relationships.
 */
class DatabaseEntityTest {

    @Test
    fun `sms message entity creation`() {
        val msg = SmsMessage(
            senderId = 1L,
            senderAddressOriginal = "10001234567",
            senderAddressNormalized = "10001234567",
            messageBody = "تبریک! شما برنده شدید",
            messageBodyHash = "abc123def456",
            receivedAt = System.currentTimeMillis(),
            mainCategory = "تبلیغاتی",
            subCategory = "قرعه‌کشی",
            classificationConfidence = 0.85f,
            classificationMethod = "RULE_BASED",
            containsUrl = true,
            containsOtp = false,
            containsPhone = false
        )
        assertEquals("10001234567", msg.senderAddressOriginal)
        assertEquals("تبلیغاتی", msg.mainCategory)
        assertTrue(msg.containsUrl)
        assertFalse(msg.containsOtp)
    }

    @Test
    fun `sms sender entity creation`() {
        val sender = SmsSender(
            senderAddressOriginal = "10001234567",
            senderAddressNormalized = "10001234567",
            prefix = "10001",
            senderType = SenderType.ORGANIZATIONAL_NUMERIC,
            senderFormat = SenderFormat.NUMERIC_1000,
            totalMessageCount = 10,
            confidenceScore = 0.9f
        )
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, sender.senderType)
        assertEquals(SenderFormat.NUMERIC_1000, sender.senderFormat)
        assertEquals(10, sender.totalMessageCount)
    }

    @Test
    fun `extracted URL entity creation`() {
        val url = ExtractedUrl(
            messageId = 1L,
            originalUrl = "https://bit.ly/abc123",
            normalizedDomain = "bit.ly",
            isShortened = true,
            isIpAddress = false
        )
        assertTrue(url.isShortened)
        assertEquals("bit.ly", url.normalizedDomain)
    }

    @Test
    fun `sender organization mapping creation`() {
        val mapping = SenderOrganizationMapping(
            senderId = 1L,
            organizationName = "بانک ملت",
            brandName = "Bank Mellat",
            relationshipType = RelationshipType.PROBABLE,
            confidenceScore = 0.75f,
            verificationStatus = VerificationStatus.UNVERIFIED
        )
        assertEquals("بانک ملت", mapping.organizationName)
        assertEquals(VerificationStatus.UNVERIFIED, mapping.verificationStatus)
    }

    @Test
    fun `message category entity creation`() {
        val category = MessageCategory(
            name = "Banking",
            nameFa = "بانکی",
            keywords = "واریز,برداشت,تراکنش,کارت",
            isEnabled = true,
            priority = 1
        )
        assertEquals("بانکی", category.nameFa)
        assertTrue(category.isEnabled)
        assertTrue(category.keywords.contains("واریز"))
    }

    @Test
    fun `collection statistics entity creation`() {
        val stats = CollectionStatistics(
            date = "2024-01-15",
            receivedCount = 50,
            retainedCount = 35,
            personalExcludedCount = 10,
            duplicateCount = 5,
            unknownSenderCount = 3
        )
        assertEquals(50, stats.receivedCount)
        assertEquals(35, stats.retainedCount)
        assertEquals(10, stats.personalExcludedCount)
    }

    @Test
    fun `sender type constants are correct`() {
        assertEquals("PERSONAL", SenderType.PERSONAL)
        assertEquals("ORGANIZATIONAL_NUMERIC", SenderType.ORGANIZATIONAL_NUMERIC)
        assertEquals("SHORT_CODE", SenderType.SHORT_CODE)
        assertEquals("FIXED_LINE", SenderType.FIXED_LINE)
        assertEquals("ALPHANUMERIC", SenderType.ALPHANUMERIC)
        assertEquals("UNKNOWN", SenderType.UNKNOWN)
    }

    @Test
    fun `verification status constants are correct`() {
        assertEquals("VERIFIED", VerificationStatus.VERIFIED)
        assertEquals("UNVERIFIED", VerificationStatus.UNVERIFIED)
        assertEquals("REVIEWED", VerificationStatus.REVIEWED)
        assertEquals("CORRECTED", VerificationStatus.CORRECTED)
    }
}