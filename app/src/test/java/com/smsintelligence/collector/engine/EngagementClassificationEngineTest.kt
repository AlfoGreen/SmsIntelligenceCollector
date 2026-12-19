package com.smsintelligence.collector.engine

import com.smsintelligence.core.domain.model.EngagementSummary
import com.smsintelligence.core.domain.model.EngagementType
import com.smsintelligence.core.engine.classifier.EngagementClassificationEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class EngagementClassificationEngineTest {

    private val engine = EngagementClassificationEngine()

    @Test
    fun `order status is action based`() {
        val result = engine.classify(
            "دیجی‌کالا: سفارش شما به شماره DK-12345 ثبت شد و در حال آماده‌سازی است.",
            "خرید کالا",
            containsOtp = false
        )
        assertEquals(EngagementType.ACTION_BASED, result)
    }

    @Test
    fun `discount campaign is advertising`() {
        val result = engine.classify(
            "جشنواره تخفیف ویژه! تا ۵۰٪ تخفیف برای تمام محصولات. فقط تا پایان هفته.",
            "تبلیغاتی",
            containsOtp = false
        )
        assertEquals(EngagementType.ADVERTISING, result)
    }

    @Test
    fun `product promotion with discount is advertising`() {
        val result = engine.classify(
            "معرفی محصول جدید: فروش ویژه با ۳۰٪ تخفیف. کد تخفیف: NOW30",
            "تبلیغاتی",
            containsOtp = false
        )
        assertEquals(EngagementType.ADVERTISING, result)
    }

    @Test
    fun `login OTP is action based`() {
        val result = engine.classify(
            "کاربر گرامی، رمز یکبار مصرف ورود به حساب شما: 123456",
            "احراز هویت",
            containsOtp = true
        )
        assertEquals(EngagementType.ACTION_BASED, result)
    }

    @Test
    fun `insurance renewal is action based`() {
        val result = engine.classify(
            "بیمه ایران: بیمه‌نامه شخص ثالث شما تمدید شد. شماره بیمه‌نامه: 12345",
            "بیمه",
            containsOtp = false
        )
        assertEquals(EngagementType.ACTION_BASED, result)
    }

    @Test
    fun `general announcement is informational`() {
        val result = engine.classify(
            "اطلاعیه: ساعات کاری شعبه در هفته آینده تغییر می‌کند.",
            "اطلاع‌رسانی",
            containsOtp = false
        )
        assertEquals(EngagementType.INFORMATIONAL, result)
    }

    @Test
    fun `bank card purchase transaction is action based`() {
        val result = engine.classify(
            "تراکنش خرید: مبلغ ۳۵۰,۰۰۰ ریال از حساب شما کسر گردید. بانک پارسیان",
            "بانکی",
            containsOtp = false
        )
        assertEquals(EngagementType.ACTION_BASED, result)
    }

    @Test
    fun `internet offer with buy wording is advertising`() {
        val result = engine.classify(
            "اینترنت 7 روزه\n7 گیگ 45,700 تومان\nخرید تا جمعه 27 آذر\nاز رایتل‌من",
            "مخابرات",
            containsOtp = false
        )
        assertEquals(EngagementType.ADVERTISING, result)
    }

    @Test
    fun `sender with both action and advertising is mixed`() {
        val summary = EngagementSummary(actionCount = 6, advertisingCount = 4)
        assertEquals(EngagementType.MIXED, summary.behaviorType)
    }

    @Test
    fun `sender with only action messages is action based`() {
        val summary = EngagementSummary(actionCount = 10, advertisingCount = 1)
        assertEquals(EngagementType.ACTION_BASED, summary.behaviorType)
    }

    @Test
    fun `sender with only advertising messages is advertising`() {
        val summary = EngagementSummary(advertisingCount = 9, informationalCount = 1)
        assertEquals(EngagementType.ADVERTISING, summary.behaviorType)
    }
}
