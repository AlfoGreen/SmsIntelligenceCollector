package com.smsintelligence.collector.engine

import com.smsintelligence.core.engine.classifier.MessageClassificationEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for message classification engine.
 * Uses realistic Persian test messages (no real personal information).
 */
class MessageClassificationEngineTest {

    private lateinit var engine: MessageClassificationEngine

    @Before
    fun setUp() {
        engine = MessageClassificationEngine()
    }

    // ---- Banking ----

    @Test
    fun `banking - deposit notification`() {
        val msg = "مشتری گرامی، مبلغ ۵۰۰,۰۰۰ تومان به حساب شما واریز شد. بانک ملت"
        val result = engine.classify(msg)
        assertEquals("بانکی", result.mainCategory)
        assertTrue(result.confidence > 0.0f)
    }

    @Test
    fun `banking - withdrawal notification`() {
        val msg = "برداشت از حساب: مبلغ ۲۰۰,۰۰۰ تومان از حساب شما برداشت شد. بانک صادرات"
        val result = engine.classify(msg)
        assertEquals("بانکی", result.mainCategory)
    }

    @Test
    fun `banking - card to card transfer`() {
        val msg = "کارت به کارت: مبلغ ۱,۰۰۰,۰۰۰ ریال به کارت مقصد منتقل شد. سامانه شتاب"
        val result = engine.classify(msg)
        assertEquals("بانکی", result.mainCategory)
    }

    @Test
    fun `banking - transaction notification`() {
        val msg = "تراکنش خرید: مبلغ ۳۵۰,۰۰۰ ریال از حساب شما کسر گردید. بانک پارسیان"
        val result = engine.classify(msg)
        assertEquals("بانکی", result.mainCategory)
    }

    // ---- Authentication / OTP ----

    @Test
    fun `authentication - login OTP`() {
        val msg = "کاربر گرامی، رمز یکبار مصرف ورود به حساب شما: 123456"
        val result = engine.classify(msg)
        assertEquals("احراز هویت", result.mainCategory)
    }

    @Test
    fun `authentication - registration verification`() {
        val msg = "کد تایید ثبت نام شما 789012 می‌باشد. دیجی‌کالا"
        val result = engine.classify(msg)
        assertEquals("احراز هویت", result.mainCategory)
    }

    @Test
    fun `authentication - password recovery`() {
        val msg = "بازیابی رمز عبور: برای تغییر رمز عبور خود از این کد استفاده کنید: 456789"
        val result = engine.classify(msg)
        assertEquals("احراز هویت", result.mainCategory)
    }

    // ---- Advertising ----

    @Test
    fun `advertising - discount promotion`() {
        val msg = "جشنواره تخفیف ویژه! تا ۵۰٪ تخفیف برای تمام محصولات. فقط تا پایان هفته."
        val result = engine.classify(msg)
        assertEquals("تبلیغاتی", result.mainCategory)
    }

    @Test
    fun `advertising - new product announcement`() {
        val msg = "معرفی محصول جدید: فروش ویژه با ۳۰٪ تخفیف. کد تخفیف: NOW30"
        val result = engine.classify(msg)
        assertEquals("تبلیغاتی", result.mainCategory)
    }

    @Test
    fun `advertising - festival campaign`() {
        val msg = "حراج بزرگ آخر فصل! پیشنهادهای ویژه تا ۷۰٪ تخفیف. فرصت استثنایی"
        val result = engine.classify(msg)
        assertEquals("تبلیغاتی", result.mainCategory)
    }

    // ---- Telecom ----

    @Test
    fun `telecom - internet package`() {
        val msg = "همراه اول: بسته اینترنت ۱۰ گیگابایتی شما فعال شد. اعتبار تا ۳۰ روز"
        val result = engine.classify(msg)
        assertEquals("مخابرات", result.mainCategory)
    }

    @Test
    fun `telecom - bill notification`() {
        val msg = "مشترک گرامی ایرانسل، قبض دوره شما صادر شد. مبلغ: ۱۵۰,۰۰۰ ریال"
        val result = engine.classify(msg)
        assertEquals("مخابرات", result.mainCategory)
    }

    @Test
    fun `telecom - recharge`() {
        val msg = "شارژ ۱۰,۰۰۰ تومانی با موفقیت برای خط شما اعمال شد. اعتبار فعلی: ۱۲,۵۰۰ تومان."
        val result = engine.classify(msg)
        assertEquals("مخابرات", result.mainCategory)
    }

    // ---- Transport / Delivery ----

    @Test
    fun `transport - post tracking`() {
        val msg = "مرسوله پستی شما با کد رهگیری 123456789012 به مقصد رسید. شرکت پست"
        val result = engine.classify(msg)
        assertEquals("حمل و نقل", result.mainCategory)
    }

    @Test
    fun `transport - ride hailing`() {
        val msg = "اسنپ: سفر شما با راننده آقای احمدی ثبت شد. کد سفر: 12345"
        val result = engine.classify(msg)
        assertEquals("حمل و نقل", result.mainCategory)
    }

    // ---- Government ----

    @Test
    fun `government - tax notification`() {
        val msg = "سازمان امور مالیاتی: مهلت ارسال اظهارنامه مالیاتی تا پایان خرداد ماه می‌باشد."
        val result = engine.classify(msg)
        assertEquals("دولتی", result.mainCategory)
    }

    @Test
    fun `government - civil registration`() {
        val msg = "سازمان ثبت احوال کشور: کارت ملی هوشمند شما آماده تحویل می‌باشد."
        val result = engine.classify(msg)
        assertEquals("دولتی", result.mainCategory)
    }

    // ---- Shopping ----

    @Test
    fun `shopping - order confirmation`() {
        val msg = "دیجی‌کالا: سفارش شما به شماره DK-12345 ثبت شد و در حال آماده‌سازی است."
        val result = engine.classify(msg)
        assertEquals("خرید کالا", result.mainCategory)
    }

    // ---- Insurance ----

    @Test
    fun `insurance - policy notification`() {
        val msg = "بیمه ایران: بیمه‌نامه شخص ثالث شما تمدید شد. شماره بیمه‌نامه: 12345"
        val result = engine.classify(msg)
        assertEquals("بیمه", result.mainCategory)
    }

    // ---- Unknown ----

    @Test
    fun `unknown - empty message`() {
        val msg = ""
        val result = engine.classify(msg)
        assertEquals("نامشخص", result.mainCategory)
        assertEquals(0.0f, result.confidence)
    }

    @Test
    fun `unknown - generic message`() {
        val msg = "سلام، خوبی؟"
        val result = engine.classify(msg)
        assertEquals("نامشخص", result.mainCategory)
    }

    // ---- New categories ----

    @Test
    fun `culture - book event`() {
        val result = engine.classify("نمایشگاه کتاب تهران امروز در مصلی آغاز شد. وزارت فرهنگ و ارشاد")
        assertEquals("فرهنگی", result.mainCategory)
    }

    @Test
    fun `art - concert`() {
        val result = engine.classify("کنسرت موسیقی ارکستر ملی در تالار وحدت برگزار می‌شود")
        assertEquals("هنری", result.mainCategory)
    }

    @Test
    fun `digital - messaging app`() {
        val result = engine.classify("نسخه جدید اپلیکیشن پیام‌رسان منتشر شد؛ برای به‌روزرسانی به سایت مراجعه کنید")
        assertEquals("ارتباطات دیجیتال", result.mainCategory)
    }

    @Test
    fun `real estate - apartment`() {
        val result = engine.classify("فروش آپارتمان ۸۰ متری در منطقه ۵ با سند مالکیت")
        assertEquals("مسکن و املاک", result.mainCategory)
    }

    @Test
    fun `automotive - service`() {
        val result = engine.classify("معاینه فنی خودرو خود را قبل از سفر انجام دهید؛ نمایندگی فروش")
        assertEquals("خودرو", result.mainCategory)
    }

    @Test
    fun `jobs - hiring`() {
        val result = engine.classify("شرکت ایرانسل دعوت به همکاری دارد؛ آگهی استخدام و شرایط حقوق و مزایا در سایت")
        assertEquals("استخدام و کاریابی", result.mainCategory)
    }

    @Test
    fun `sports - football`() {
        val result = engine.classify("تیم ملی فوتبال ایران در مسابقات مقدماتی جام جهانی بازی خواهد کرد")
        assertEquals("ورزش", result.mainCategory)
    }

    @Test
    fun `food - restaurant order`() {
        val result = engine.classify("سفارش غذا از رستوران؛ منو و پیک غذا")
        assertEquals("غذا و رستوران", result.mainCategory)
    }

    @Test
    fun `finance - stock market`() {
        val result = engine.classify("بورس تهران: شاخص کل صعودی شد؛ سرمایه‌گذاری در صندوق‌های سهامی")
        assertEquals("مالی و سرمایه‌گذاری", result.mainCategory)
    }

    // ---- Confidence ----

    @Test
    fun `banking messages have reasonable confidence`() {
        val msg = "بانک ملی: واریز مبلغ به حساب شما انجام شد. شبا: IR123456789012345678901234"
        val result = engine.classify(msg)
        assertTrue("Banking confidence too low: ${result.confidence}",
            result.confidence > 0.0f)
    }
}