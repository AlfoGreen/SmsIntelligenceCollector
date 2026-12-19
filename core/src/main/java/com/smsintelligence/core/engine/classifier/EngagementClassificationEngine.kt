package com.smsintelligence.core.engine.classifier

import com.smsintelligence.core.domain.model.EngagementType
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_ADVERTISING
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_AUTHENTICATION
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_BANKING
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_INSURANCE
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_NOTIFICATION
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_SHOPPING
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_TELECOM
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_TRANSPORT
import com.smsintelligence.core.engine.classifier.MessageClassificationEngine.Companion.CAT_UTILITIES
import com.smsintelligence.core.util.TextNormalizer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * First-pass rule based separation of:
 *  - ACTION_BASED: transactional / user-action driven messages
 *  - ADVERTISING: promotional messages
 *  - INFORMATIONAL: general service / information messages
 *
 * The classifier works on the original (pre-redaction) body so OTP messages,
 * whose stored body is a placeholder, can still be recognised as action based.
 * Only the resulting label is persisted.
 */
@Singleton
class EngagementClassificationEngine @Inject constructor() {

    private data class Signal(val keyword: String, val weight: Float)

    private fun signals(vararg pairs: Pair<String, Float>): List<Signal> =
        pairs.map { Signal(TextNormalizer.normalize(it.first), it.second) }

    private val promotionalSignals = signals(
        "کد تخفیف" to 2.5f,
        "تخفیف ویژه" to 2.0f,
        "فروش ویژه" to 2.0f,
        "پیشنهاد ویژه" to 1.8f,
        "حراج" to 2.0f,
        "جشنواره فروش" to 2.0f,
        "جشنواره" to 1.2f,
        "تخفیف" to 1.5f,
        "ارسال رایگان" to 1.5f,
        "فرصت محدود" to 1.5f,
        "فقط تا" to 1.0f,
        "تا سقف" to 0.8f,
        "خرید کنید" to 2.0f,
        "ثبت نام کنید" to 1.5f,
        "همین حالا" to 1.0f,
        "قرعه کشی" to 1.8f,
        "قرعه‌کشی" to 1.8f,
        "جایزه" to 1.0f,
        "هدیه" to 0.8f,
        "محصول جدید" to 1.2f,
        "مدل جدید" to 1.2f,
        "معرفی محصول" to 1.2f,
        "بازگشایی" to 1.0f,
        "کمپین" to 1.2f,
        "بخر" to 0.9f,
        "بخرید" to 0.9f,
        "خرید" to 0.7f,
        "شارژ کن" to 0.7f,
        "فعال‌سازی" to 0.5f,
        "فعالسازی" to 0.5f,
        "فقط با" to 0.8f,
        "فرصت" to 0.4f,
        "پیشنهاد" to 0.4f,
        "قیمت" to 0.3f,
        "تومان" to 0.2f,
        "رایگان" to 0.5f,
        "ویژه" to 0.6f,
        "ارزان" to 0.8f,
        "درصد" to 0.3f,
        "لغو 11" to 0.3f
    )

    private val actionSignals = signals(
        "کد تایید" to 3.0f,
        "کد تأیید" to 3.0f,
        "رمز پویا" to 3.0f,
        "رمز یکبار مصرف" to 3.0f,
        "رمز یکبارمصرف" to 3.0f,
        "کد ورود" to 3.0f,
        "کد فعال‌سازی" to 2.0f,
        "کد امنیتی" to 2.0f,
        "otp" to 3.0f,
        "verification code" to 2.0f,
        "سفارش شما" to 2.5f,
        "شماره سفارش" to 2.5f,
        "ثبت سفارش" to 2.0f,
        "سفارش" to 1.0f,
        "ارسال شد" to 2.0f,
        "ارسال گردید" to 2.0f,
        "تحویل" to 1.2f,
        "مرسوله" to 1.5f,
        "کد رهگیری" to 2.0f,
        "شماره پیگیری" to 2.0f,
        "پیگیری" to 1.0f,
        "پرداخت موفق" to 2.5f,
        "پرداخت ناموفق" to 2.5f,
        "پرداخت شد" to 2.0f,
        "پرداخت" to 1.0f,
        "واریز" to 2.0f,
        "برداشت" to 2.0f,
        "تراکنش" to 1.5f,
        "موجودی" to 0.8f,
        "مانده" to 0.8f,
        "فاکتور" to 1.5f,
        "صورتحساب" to 1.5f,
        "قبض" to 1.0f,
        "بدهی" to 0.8f,
        "رسید" to 1.0f,
        "تایید شد" to 2.0f,
        "تأیید شد" to 2.0f,
        "فعال شد" to 1.5f,
        "غیرفعال شد" to 1.5f,
        "غیر فعال شد" to 1.5f,
        "تمدید شد" to 1.5f,
        "شارژ شد" to 1.5f,
        "مسدود شد" to 1.5f,
        "لغو شد" to 1.5f,
        "ثبت شد" to 1.0f,
        "ثبت نام" to 0.8f,
        "عضویت" to 0.8f,
        "ورود" to 0.8f,
        "لاگین" to 1.0f,
        "تغییر رمز" to 2.0f,
        "بازیابی رمز" to 2.0f,
        "بلیط" to 1.5f,
        "بلیت" to 1.5f,
        "پرواز" to 1.5f,
        "رزرو" to 1.5f,
        "نوبت" to 1.5f,
        "حضور" to 0.8f,
        "تاخیر" to 1.0f,
        "لغو پرواز" to 2.0f,
        "خسارت" to 1.2f,
        "بیمه نامه" to 1.0f,
        "بیمه‌نامه" to 1.0f,
        "پرداخت خسارت" to 2.0f,
        "کارت به کارت" to 2.0f,
        "انتقال وجه" to 2.0f,
        "حساب شما" to 0.8f,
        "کارت شما" to 0.8f,
        "خرید موفق" to 2.0f,
        "خرید شما" to 1.5f,
        "ناموفق" to 1.5f,
        "موفق" to 0.3f,
        "رمز" to 0.4f,
        "کد" to 0.2f
    )

    private val informationalSignals = signals(
        "اطلاعیه" to 1.5f,
        "اطلاع‌رسانی" to 1.5f,
        "به اطلاع" to 1.5f,
        "اخبار" to 1.2f,
        "خبر" to 0.8f,
        "روزنامه" to 1.5f,
        "رسانه" to 1.0f,
        "گزارش" to 0.8f,
        "تغییر" to 0.8f,
        "به‌روزرسانی" to 0.8f,
        "به روز رسانی" to 0.8f,
        "بروزرسانی" to 0.8f,
        "بروز رسانی" to 0.8f,
        "نسخه جدید" to 1.0f,
        "در دسترس" to 0.3f,
        "قوانین" to 0.8f,
        "ساعات کاری" to 1.0f,
        "تعطیلی" to 0.8f,
        "قطعی" to 1.5f,
        "تعمیرات" to 1.0f,
        "هشدار" to 0.8f,
        "یادآوری" to 0.8f,
        "اعلام" to 0.8f,
        "مشتری گرامی" to 0.3f,
        "کاربر گرامی" to 0.3f,
        "همراه گرامی" to 0.3f,
        "همراهان گرامی" to 0.3f,
        "کاربران گرامی" to 0.3f,
        "قابل توجه" to 1.0f,
        "بیانیه" to 1.0f,
        "توصیه" to 0.5f,
        "راهنما" to 0.6f,
        "آموزش" to 0.6f
    )

    private fun score(text: String, list: List<Signal>): Float =
        list.sumOf { if (text.contains(it.keyword)) it.weight.toDouble() else 0.0 }.toFloat()

    fun classify(message: String, category: String, containsOtp: Boolean): String {
        val text = TextNormalizer.normalize(message)

        var promotional = score(text, promotionalSignals)
        var action = score(text, actionSignals)
        var informational = score(text, informationalSignals)

        if (containsOtp) action += 3.0f

        when (category) {
            CAT_ADVERTISING -> promotional += 1.0f
            CAT_AUTHENTICATION -> action += 1.5f
            CAT_NOTIFICATION -> informational += 1.0f
            CAT_BANKING, CAT_SHOPPING, CAT_TRANSPORT, CAT_INSURANCE,
            CAT_TELECOM, CAT_UTILITIES -> if (action > 0f) action += 0.3f
        }

        val best = maxOf(promotional, action, informational)
        if (best < 0.6f) return EngagementType.UNKNOWN

        return when {
            promotional >= action && promotional >= informational -> EngagementType.ADVERTISING
            action >= promotional && action >= informational -> EngagementType.ACTION_BASED
            informational >= promotional && informational >= action -> EngagementType.INFORMATIONAL
            else -> EngagementType.UNKNOWN
        }
    }
}
