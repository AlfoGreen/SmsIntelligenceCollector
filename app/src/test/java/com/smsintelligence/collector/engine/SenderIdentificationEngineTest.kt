package com.smsintelligence.collector.engine

import com.smsintelligence.core.database.entity.SenderType
import com.smsintelligence.core.engine.sender.SenderIdentificationEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for sender identification engine.
 * Tests classification of various sender formats.
 */
class SenderIdentificationEngineTest {

    private lateinit var engine: SenderIdentificationEngine

    @Before
    fun setUp() {
        engine = SenderIdentificationEngine()
    }

    // ---- Iranian Mobile Numbers ----

    @Test
    fun `iranian mobile - standard 09xx format`() {
        val result = engine.identify("09121234567")
        assertEquals(SenderType.PERSONAL, result.senderType)
        assertTrue(result.isPersonal)
        assertEquals("09121234567", result.normalizedAddress)
    }

    @Test
    fun `iranian mobile - with country code +98`() {
        val result = engine.identify("+989121234567")
        assertEquals(SenderType.PERSONAL, result.senderType)
        assertEquals("09121234567", result.normalizedAddress)
    }

    @Test
    fun `iranian mobile - with 98 prefix no plus`() {
        val result = engine.identify("989121234567")
        assertEquals(SenderType.PERSONAL, result.senderType)
        assertEquals("09121234567", result.normalizedAddress)
    }

    @Test
    fun `iranian mobile - with persian digits`() {
        val result = engine.identify("۰۹۱۲۱۲۳۴۵۶۷")
        assertEquals(SenderType.PERSONAL, result.senderType)
        assertEquals("09121234567", result.normalizedAddress)
    }

    // ---- International Mobile Numbers ----

    @Test
    fun `international mobile - UK format`() {
        val result = engine.identify("+447911123456")
        assertEquals(SenderType.PERSONAL, result.senderType)
        assertTrue(result.isPersonal)
        assertEquals("+447911123456", result.normalizedAddress)
    }

    // ---- Organizational Numeric Senders ----

    @Test
    fun `organizational numeric - 1000 prefix`() {
        val result = engine.identify("10001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertFalse(result.isPersonal)
        assertEquals("1000", result.prefix.take(4))
    }

    @Test
    fun `organizational numeric - 2000 prefix`() {
        val result = engine.identify("20001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `organizational numeric - 3000 prefix`() {
        val result = engine.identify("30001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `organizational numeric - 5000 prefix`() {
        val result = engine.identify("50001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `organizational numeric - 1000 with +98 country code`() {
        val result = engine.identify("+9810001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("10001234567", result.normalizedAddress)
        assertEquals("10001", result.prefix)
    }

    @Test
    fun `organizational numeric - 2000 with +98 country code`() {
        val result = engine.identify("+9820006543210")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("20006543210", result.normalizedAddress)
    }

    @Test
    fun `organizational numeric - 3000 with +98 country code`() {
        val result = engine.identify("+9830001112233")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("30001112233", result.normalizedAddress)
    }

    @Test
    fun `organizational numeric - 5000 with +98 country code`() {
        val result = engine.identify("+9850001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("50001234567", result.normalizedAddress)
    }

    @Test
    fun `organizational numeric - 1000 with 98 without plus`() {
        val result = engine.identify("9810001234567")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("10001234567", result.normalizedAddress)
    }

    @Test
    fun `organizational numeric - +98 with persian digits`() {
        // +۹۸۱۰۰۰۱۲۳۴۵۶۷
        val result = engine.identify("+۹۸۱۰۰۰۱۲۳۴۵۶۷")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("10001234567", result.normalizedAddress)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `organizational numeric - +98 with mixed persian digits`() {
        // A realistic case where +98 is English but digits are Persian
        val result = engine.identify("+981000۱۲۳۴۵۶۷")
        assertEquals(SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals("10001234567", result.normalizedAddress)
    }

    // ---- Short Codes ----

    @Test
    fun `short code - 4 digit`() {
        val result = engine.identify("1234")
        assertEquals(SenderType.SHORT_CODE, result.senderType)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `short code - 5 digit`() {
        val result = engine.identify("12345")
        assertEquals(SenderType.SHORT_CODE, result.senderType)
    }

    @Test
    fun `short code - 3 digit`() {
        val result = engine.identify("123")
        assertEquals(SenderType.SHORT_CODE, result.senderType)
    }

    // ---- Alphanumeric Senders ----

    @Test
    fun `alphanumeric sender - English`() {
        val result = engine.identify("Digikala")
        assertEquals(SenderType.ALPHANUMERIC, result.senderType)
        assertTrue(engine.isAlphanumeric("Digikala"))
    }

    @Test
    fun `alphanumeric sender - mixed`() {
        val result = engine.identify("Shop123")
        assertEquals(SenderType.ALPHANUMERIC, result.senderType)
    }

    // ---- Fixed Line ----

    @Test
    fun `fixed line - tehran`() {
        val result = engine.identify("02112345678")
        assertEquals(SenderType.FIXED_LINE, result.senderType)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `fixed line - with +98 country code`() {
        val result = engine.identify("+982112345678")
        assertEquals(SenderType.FIXED_LINE, result.senderType)
        assertEquals("02112345678", result.normalizedAddress)
    }

    @Test
    fun `fixed line - isfahan`() {
        val result = engine.identify("03112345678")
        assertEquals(SenderType.FIXED_LINE, result.senderType)
    }

    // ---- Unknown Formats ----

    @Test
    fun `unknown sender - unusual number`() {
        val result = engine.identify("99999")
        assertEquals(SenderType.SHORT_CODE, result.senderType)
    }

    @Test
    fun `empty sender should not crash`() {
        val result = engine.identify("")
        assertEquals(SenderType.UNKNOWN, result.senderType)
    }

    // ---- Normalization ----

    @Test
    fun `normalize - persian digits to english`() {
        val normalized = engine.normalizeNumber("۰۹۱۲۱۲۳۴۵۶۷")
        assertEquals("09121234567", normalized)
    }

    @Test
    fun `normalize - arabic digits to english`() {
        val normalized = engine.normalizeNumber("٠٩١٢١٢٣٤٥٦٧")
        assertEquals("09121234567", normalized)
    }

    @Test
    fun `normalize - remove spaces and dashes`() {
        val normalized = engine.normalizeNumber("0912 123-4567")
        assertEquals("09121234567", normalized)
    }

    @Test
    fun `normalize - mobile with +98`() {
        val normalized = engine.normalizeNumber("+989121234567")
        assertEquals("09121234567", normalized)
    }

    @Test
    fun `normalize - organizational 1000 with +98`() {
        val normalized = engine.normalizeNumber("+9810001234567")
        assertEquals("10001234567", normalized)
    }

    @Test
    fun `normalize - organizational 2000 with +98`() {
        val normalized = engine.normalizeNumber("+9820006543210")
        assertEquals("20006543210", normalized)
    }

    @Test
    fun `normalize - organizational 5000 with 98 without plus`() {
        val normalized = engine.normalizeNumber("9850001234567")
        assertEquals("50001234567", normalized)
    }

    @Test
    fun `organizational numeric - 9000 prefix`() {
        val result = engine.identify("90001234567")
        assertEquals(com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals(com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_9000, result.senderFormat)
        assertFalse(result.isPersonal)
    }

    @Test
    fun `normalize - organizational 9000 with +98`() {
        val normalized = engine.normalizeNumber("+9890001234567")
        assertEquals("90001234567", normalized)
    }

    @Test
    fun `short 9000 service number with +98`() {
        val result = engine.identify("+9890007602")
        assertEquals("90007602", result.normalizedAddress)
        assertEquals(com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals(com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_9000, result.senderFormat)
    }

    @Test
    fun `short 9000 service number with leading zero`() {
        val result = engine.identify("090007602")
        assertEquals("90007602", result.normalizedAddress)
        assertEquals(com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC, result.senderType)
        assertEquals(com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_9000, result.senderFormat)
    }

    @Test
    fun `normalize - fixed line with +98`() {
        val normalized = engine.normalizeNumber("+982112345678")
        assertEquals("02112345678", normalized)
    }

    @Test
    fun `normalize - organizational with persian digits and +98`() {
        // +۹۸۱۰۰۰۱۲۳۴۵۶۷
        val normalized = engine.normalizeNumber("+۹۸۱۰۰۰۱۲۳۴۵۶۷")
        assertEquals("10001234567", normalized)
    }

    // ---- Prefix Extraction ----

    @Test
    fun `prefix - iranian mobile`() {
        val prefix = engine.extractPrefix("09121234567")
        assertEquals("09121", prefix)
    }

    @Test
    fun `prefix - organizational`() {
        val prefix = engine.extractPrefix("10001234567")
        assertEquals("10001", prefix)
    }

    // ---- Confidence ----

    @Test
    fun `confidence - known types have high confidence`() {
        val result = engine.identify("10001234567")
        assertTrue(result.confidenceScore >= 0.8f)
    }

    @Test
    fun `confidence - unknown types have low confidence`() {
        val result = engine.identify("??")
        assertTrue(result.confidenceScore < 0.5f)
    }
}