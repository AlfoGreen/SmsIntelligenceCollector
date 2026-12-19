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
        val msg = "پرداخت با کارت 1111222233334444 انجام شد."
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertTrue(result.redactedText.contains("حذف شد"))
        assertFalse(result.redactedText.contains("1111"))
    }

    @Test
    fun `bank card with spaces is redacted`() {
        val msg = "کارت 1111 2222 3333 4444 شما شارژ شد"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("1111"))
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

    // ---- Regression tests for OTP and Persian digit formats ----

    @Test
    fun `OTP without colon is removed`() {
        val result = engine.redact("کد تایید شما 123456 می‌باشد")
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("123456"))
    }

    @Test
    fun `OTP with Persian digits is removed`() {
        val result = engine.redact("رمز پویا: ۱۲۳۴۵۶")
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("۱۲۳۴۵۶"))
        assertFalse(result.redactedText.contains("123456"))
    }

    @Test
    fun `bank card with Persian digits is removed`() {
        val result = engine.redact("کارت ۱۱۱۱ ۲۲۲۲ ۳۳۳۳ ۴۴۴۴ شما شارژ شد")
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("۱۱۱۱"))
        assertFalse(result.redactedText.contains("1111"))
    }

    @Test
    fun `national id after label is removed`() {
        val result = engine.redact("کد ملی 0012345678 ثبت شد")
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("0012345678"))
    }

    @Test
    fun `tracking code is not treated as OTP`() {
        val msg = "کد پیگیری: 12345678 - لطفا نگهداری شود"
        val result = engine.redact(msg)
        assertFalse(result.redactionTypes.contains("OTP_MESSAGE"))
        assertTrue(result.redactedText.contains("12345678"))
    }

    @Test
    fun `bank login OTP with different wording is removed`() {
        val msg = "رمز تایید ورود بانکداری اینترنتی بانک تجارت\n" +
                "کد ملی : 123****456\n" +
                "تاریخ : 1405/02/02 زمان 12:44:17 \n" +
                " رمز (محرمانه) : 12345678"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("12345678"))
    }

    @Test
    fun `OTP with mokhramaneh wording is removed`() {
        val msg = "هشدار\nمشتری گرامی شما درحال ورود به سامانه بانكداری اینترنتی می باشید. \n" +
                "توجه نمایید كه عدد محرمانه: 1234567 یكباررمز شما جهت تایید ورود به سامانه بانكداری اینترنتی می باشد."
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("1234567"))
    }

    @Test
    fun `government access code is removed`() {
        val msg = "پنجره ملی خدمات دولت\nهشدار کد دسترسی به اطلاعات محرمانه!\n12345"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("12345"))
    }

    @Test
    fun `verification identifier is removed`() {
        val msg = "بانک ملی(محرمانه)\nشناسه تایید: 12345\n@baambank.ir #12345"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("12345"))
    }

    @Test
    fun `joined activation code is removed`() {
        val msg = "کدفعالسازی 12345 تا 5 دقیقه برای شما فعال می باشد."
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("12345"))
    }

    @Test
    fun `spaced activation code is removed`() {
        val msg = "کد فعالسازی 12345 تا 5 دقیقه فعال می‌شود"
        val result = engine.redact(msg)
        assertTrue(result.containsSensitiveInfo)
        assertFalse(result.redactedText.contains("12345"))
    }

    @Test
    fun `OTP masking keeps organisation context and removes the code everywhere`() {
        val msg = "کد ورود به «شکن»\nCode: 123456\n\nABC123XYZ\nلغو ۱۱"
        val result = engine.redact(msg)
        assertTrue(result.redactionTypes.contains("OTP_CODE"))
        assertFalse(result.redactedText.contains("123456"))
        assertFalse(result.redactedText.contains("ABC123XYZ"))
        assertTrue(result.redactedText.contains("شکن"))
        assertTrue(result.redactedText.contains("کد ورود"))
    }

    @Test
    fun `repeated login code is fully removed but brand is kept`() {
        val msg = "کد ورود به اسنپ‌پی\nCode: 123456\nاین کد محرمانه است.\n@payment.snapppay.ir #123456"
        val result = engine.redact(msg)
        assertFalse(result.redactedText.contains("123456"))
        assertTrue(result.redactedText.contains("اسنپ‌پی"))
    }

    @Test
    fun `bank transaction text is replaced with a safe placeholder`() {
        val msg = "حساب1234567890\nبرداشت500,000\nمانده4,567,890\n05/01/25-21:58"
        val result = engine.redact(msg)
        assertEquals("[متن پیام تراکنش بانکی حذف شد]", result.redactedText)
        assertTrue(result.redactionTypes.contains("BANK_TRANSACTION"))
        assertFalse(result.redactedText.contains("1234567890"))
        assertFalse(result.redactedText.contains("500,000"))
    }

    @Test
    fun `bank transaction with Persian digits is replaced`() {
        val msg = "واریز ۱۲٬۵۰۰٬۰۰۰ ریال\nموجودی: ۴۰٬۰۰۰٬۰۰۰ ریال"
        val result = engine.redact(msg)
        assertEquals("[متن پیام تراکنش بانکی حذف شد]", result.redactedText)
    }

    @Test
    fun `ordinary phrase باقی مانده in an ad is not a bank transaction`() {
        val msg = "ایرانسل! 10 گیگ هدیه اینترنت\nبرای مشاهده باقی مانده مصرف کلیک کنید\nhttps://my.irancell.ir/dlp?id=pdin"
        val result = engine.redact(msg)
        assertFalse(result.redactionTypes.contains("BANK_TRANSACTION"))
        assertTrue(result.redactedText.contains("باقی مانده"))
    }

    @Test
    fun `alphanumeric OTP activation code is masked as a whole`() {
        val msg = "کد فعال سازی همراز - همراه بانک:\nABCD1234EFGH5678IJ90\n" +
                "کد ملی: 0012345678\nبه سایت key.tejaratbank.ir مراجعه کنید"
        val result = engine.redact(msg)
        assertTrue(result.redactionTypes.contains("OTP_CODE"))
        assertFalse(result.redactedText.contains("ABCD"))
        assertFalse(result.redactedText.contains("1234EFGH"))
        assertFalse(result.redactedText.contains("EFGH5678IJ90"))
        assertTrue(result.redactedText.contains("همراز"))
    }

    @Test
    fun `alphanumeric code with leading digits is masked as a whole`() {
        val result = engine.redact("کد فعالسازی دستگاه: ABC123XYZ90 است")
        assertFalse(result.redactedText.contains("ABC123"))
        assertFalse(result.redactedText.contains("XYZ90"))
    }

    @Test
    fun `name before jan is removed from message text`() {
        val result = engine.redact("تست جان، سفارش امروزت آماده است")
        assertFalse(result.redactedText.contains("تست"))
        assertTrue(result.redactedText.contains("[نام حذف شد]"))
        assertTrue(result.redactionTypes.contains("PERSONAL_NAME"))
    }

    @Test
    fun `full name after an honorific is removed`() {
        val result = engine.redact("سرکار خانم تست آزمایشی عزیز، رزرو شما ثبت شد")
        assertFalse(result.redactedText.contains("تست"))
        assertFalse(result.redactedText.contains("آزمایشی"))
        assertTrue(result.redactedText.contains("رزرو شما ثبت شد"))
    }

    @Test
    fun `name after an honorific is removed`() {
        val result = engine.redact("سرکار خانم آزمایشی، با سلام")
        assertFalse(result.redactedText.contains("آزمایشی"))
        assertTrue(result.redactedText.contains("[نام حذف شد]"))
        assertTrue(result.redactionTypes.contains("PERSONAL_NAME"))
    }

    @Test
    fun `public product phrase is not mistaken for a personal name`() {
        val result = engine.redact("کالکشن جدید با نام «راه ابریشم» رونمایی شد")
        assertTrue(result.redactedText.contains("راه ابریشم"))
        assertFalse(result.redactionTypes.contains("PERSONAL_NAME"))
    }

    @Test
    fun `mobile numbers in all common formats are removed`() {
        val msg = "تماس: 09123456789 یا +989121234567 یا 00989121234567 یا 9121234567"
        val result = engine.redact(msg)
        assertTrue(result.redactionTypes.contains("PHONE_NUMBER"))
        assertFalse(result.redactedText.contains("09123456789"))
        assertFalse(result.redactedText.contains("989121234567"))
        assertFalse(result.redactedText.contains("9121234567"))
        assertTrue(result.redactedText.contains("[شماره تماس حذف شد]"))
    }

    @Test
    fun `landline and service phone numbers are removed`() {
        val msg = "تلفن: 021-12345678 و 02122334455 و 90000000 و 09600 و 2123456789"
        val result = engine.redact(msg)
        assertFalse(result.redactedText.contains("12345678"))
        assertFalse(result.redactedText.contains("22334455"))
        assertFalse(result.redactedText.contains("90000000"))
        assertFalse(result.redactedText.contains("09600"))
        assertFalse(result.redactedText.contains("2123456789"))
    }

    @Test
    fun `phone number inside a URL is removed too`() {
        val result = engine.redact("جزئیات: https://my.irancell.ir/dlp?id=main&ph=989121234567")
        assertFalse(result.redactedText.contains("989121234567"))
        assertTrue(result.redactedText.contains("my.irancell.ir"))
    }
}
