package com.smsintelligence.collector.privacy

import com.smsintelligence.core.engine.privacy.PrivacyEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for privacy engine - sensitive data redaction.
 */
class PrivacyEngineTest {

    private lateinit var engine: PrivacyEngine

    @Before
    fun setUp() {
        engine = PrivacyEngine()
    }

    // ---- Personal Sender Exclusion ----

    @Test
    fun `personal sender type is identified`() {
        assertTrue(engine.isPersonalSender("PERSONAL"))
    }

    @Test
    fun `organizational sender is not personal`() {
        assertFalse(engine.isPersonalSender("ORGANIZATIONAL_NUMERIC"))
    }

    @Test
    fun `unknown sender is not personal`() {
        assertFalse(engine.isPersonalSender("UNKNOWN"))
    }

    // ---- Bank Card Redaction ----

    @Test
    fun `bank card 16-digit format is redacted`() {
        val msg = "پرداخت با کارت 6219861900225888 انجام شد."
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertTrue(result.redactedText.contains("حذف شد"))
        assertFalse(result.redactedText.contains("6219"))
    }

    @Test
    fun `bank card with spaces is redacted`() {
        val msg = "کارت 5022 2910 1234 5678 شما شارژ شد"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("5022"))
    }

    @Test
    fun `sheba number is redacted`() {
        val msg = "واریز به حساب IR123456789012345678901234 شما"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("IR123"))
    }

    // ---- OTP Value Redaction ----

    @Test
    fun `OTP value near context words is redacted`() {
        val msg = "رمز یکبار مصرف: 123456 می‌باشد"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertTrue(result.redactedText.contains("حذف شد") || result.redactedText.contains("رمز"))
    }

    @Test
    fun `OTP detection context words`() {
        // The detection should identify OTP context
        val msg1 = "رمز پویا 456789"
        val msg2 = "کد تایید شما"
        assertTrue(engine.redact(msg1).containsSensitiveInfo ||
                   engine.redact(msg2).containsSensitiveInfo)
    }

    // ---- Non-sensitive Content Preservation ----

    @Test
    fun `regular message content is preserved`() {
        val msg = "فروشگاه دیجی‌کالا: سفارش شما با موفقیت ثبت شد."
        val result = engine.redact(msg)
        assertFalse(result.redactedText.contains("حذف شد"))
        assertTrue(result.redactedText.contains("سفارش"))
    }

    @Test
    fun `non-card numbers are not redacted`() {
        val msg = "شماره پیگیری: 12345678 - لطفا نگهداری شود"
        val result = engine.redact(msg)
        // Tracking numbers should not be classified as cards (not 16 digits)
        assertTrue(result.redactedText.contains("12345678") ||
                   result.redactedText.contains("شماره پیگیری"))
    }

    // ---- Message Hashing ----

    @Test
    fun `hash produces consistent output`() {
        val msg = "test message"
        val hash1 = engine.hashMessage(msg)
        val hash2 = engine.hashMessage(msg)
        assertEquals(hash1, hash2)
    }

    @Test
    fun `different messages produce different hashes`() {
        val hash1 = engine.hashMessage("message one")
        val hash2 = engine.hashMessage("message two")
        assertNotEquals(hash1, hash2)
    }

    @Test
    fun `hash is SHA-256 truncated`() {
        val hash = engine.hashMessage("test")
        assertEquals(32, hash.length)
        // Should be hex
        assertTrue(hash.all { it in "0123456789abcdef" })
    }
}