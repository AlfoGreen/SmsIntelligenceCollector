package com.smsintelligence.core.engine.classifier

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rule-based message classification engine for Persian SMS messages.
 *
 * Uses keyword matching with configurable dictionaries.
 * Designed to be extensible for future AI-based classification.
 */
@Singleton
class MessageClassificationEngine @Inject constructor() {

    companion object {
        // Main category constants
        const val CAT_BANKING = "بانکی"
        const val CAT_AUTHENTICATION = "احراز هویت"
        const val CAT_ADVERTISING = "تبلیغاتی"
        const val CAT_SHOPPING = "خرید و فروشگاهی"
        const val CAT_GOVERNMENT = "دولتی"
        const val CAT_TELECOM = "مخابرات"
        const val CAT_TRANSPORT = "حمل و نقل"
        const val CAT_INSURANCE = "بیمه"
        const val CAT_HEALTHCARE = "پزشکی"
        const val CAT_EDUCATION = "آموزشی"
        const val CAT_UTILITIES = "قبوض و خدمات"
        const val CAT_LEGAL = "حقوقی و قضایی"
        const val CAT_NOTIFICATION = "اطلاع‌رسانی"
        const val CAT_CHARITY = "خیریه"
        const val CAT_TRAVEL = "گردشگری"
        const val CAT_SECURITY = "امنیتی"
        const val CAT_UNKNOWN = "نامشخص"

        // English aliases for database
        const val CAT_BANKING_EN = "Banking"
        const val CAT_AUTHENTICATION_EN = "Authentication"
        const val CAT_ADVERTISING_EN = "Advertising"
        const val CAT_SHOPPING_EN = "Shopping"
        const val CAT_GOVERNMENT_EN = "Government"
        const val CAT_TELECOM_EN = "Telecom"
        const val CAT_TRANSPORT_EN = "Transport"
        const val CAT_INSURANCE_EN = "Insurance"
        const val CAT_HEALTHCARE_EN = "Healthcare"
        const val CAT_EDUCATION_EN = "Education"
        const val CAT_UTILITIES_EN = "Utilities"
        const val CAT_LEGAL_EN = "Legal"
        const val CAT_NOTIFICATION_EN = "Notification"
        const val CAT_CHARITY_EN = "Charity"
        const val CAT_TRAVEL_EN = "Travel"
        const val CAT_SECURITY_EN = "Security"
        const val CAT_UNKNOWN_EN = "Unknown"
    }

    data class ClassificationResult(
        val mainCategory: String,
        val mainCategoryEn: String,
        val subCategory: String,
        val confidence: Float,
        val method: String = "RULE_BASED",
        val matchedKeywords: List<String> = emptyList()
    )

    private val categoryKeywords: Map<String, CategoryKeywords> = buildCategoryMap()

    /**
     * Classify a message based on its content and sender information.
     */
    fun classify(message: String, senderAddress: String = ""): ClassificationResult {
        val normalized = normalizeText(message)
        val results = mutableListOf<Pair<String, ClassificationMatch>>()

        for ((category, keywords) in categoryKeywords) {
            val match = findBestMatch(normalized, keywords)
            if (match != null) {
                results.add(category to match)
            }
        }

        // Sort by confidence (score * weight)
        results.sortByDescending { it.second.score * it.second.weight }

        return if (results.isNotEmpty()) {
            val best = results.first()
            ClassificationResult(
                mainCategory = best.first,
                mainCategoryEn = getEnglishName(best.first),
                subCategory = best.second.subCategory,
                confidence = best.second.score,
                matchedKeywords = best.second.matchedWords
            )
        } else {
            ClassificationResult(
                mainCategory = CAT_UNKNOWN,
                mainCategoryEn = CAT_UNKNOWN_EN,
                subCategory = "",
                confidence = 0.0f
            )
        }
    }

    private fun findBestMatch(
        normalizedText: String,
        keywords: CategoryKeywords
    ): ClassificationMatch? {
        val matchedWords = mutableListOf<String>()
        var totalScore = 0f
        var matchedSubCategory = ""

        // Check main keywords
        for (keyword in keywords.mainKeywords) {
            if (normalizedText.contains(keyword)) {
                matchedWords.add(keyword)
                totalScore += 1.0f
            }
        }

        // Check subcategory keywords for finer classification
        for ((subCat, subKeywords) in keywords.subCategoryKeywords) {
            for (keyword in subKeywords) {
                if (normalizedText.contains(keyword)) {
                    matchedWords.add(keyword)
                    totalScore += 0.8f
                    if (matchedSubCategory.isEmpty()) {
                        matchedSubCategory = subCat
                    }
                }
            }
        }

        // Check exclusion keywords (reduce confidence if matched)
        for (exclusion in keywords.exclusionKeywords) {
            if (normalizedText.contains(exclusion)) {
                totalScore -= 0.5f
            }
        }

        if (matchedWords.isEmpty()) return null

        val confidence = (totalScore / (matchedWords.size + 1)).coerceIn(0.0f, 1.0f)

        return ClassificationMatch(
            score = confidence,
            weight = keywords.weight,
            subCategory = matchedSubCategory,
            matchedWords = matchedWords
        )
    }

    data class ClassificationMatch(
        val score: Float,
        val weight: Float,
        val subCategory: String,
        val matchedWords: List<String>
    )

    data class CategoryKeywords(
        val weight: Float,
        val mainKeywords: List<String>,
        val subCategoryKeywords: Map<String, List<String>>,
        val exclusionKeywords: List<String> = emptyList()
    )

    private fun normalizeText(text: String): String {
        // Convert Persian digits to English
        val persianDigits = "۰۱۲۳۴۵۶۷۸۹"
        val englishDigits = "0123456789"
        var result = text
        persianDigits.forEachIndexed { i, c ->
            result = result.replace(c, englishDigits[i])
        }
        // Convert Arabic digits
        val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
        arabicDigits.forEachIndexed { i, c ->
            result = result.replace(c, englishDigits[i])
        }
        // Normalize Persian characters
        result = result
            .replace('\u06CC', '\u064A') // Persian yeh -> Arabic yeh
            .replace('\u06A9', '\u0643') // Persian keh -> Arabic kaf
            .replace('\u0649', '\u064A') // Alef maqsura -> yeh
            .replace('\u0629', '\u0647') // Teh marbuta -> heh

        return result.trim().lowercase()
    }

    private fun getEnglishName(persianName: String): String {
        return when (persianName) {
            CAT_BANKING -> CAT_BANKING_EN
            CAT_AUTHENTICATION -> CAT_AUTHENTICATION_EN
            CAT_ADVERTISING -> CAT_ADVERTISING_EN
            CAT_SHOPPING -> CAT_SHOPPING_EN
            CAT_GOVERNMENT -> CAT_GOVERNMENT_EN
            CAT_TELECOM -> CAT_TELECOM_EN
            CAT_TRANSPORT -> CAT_TRANSPORT_EN
            CAT_INSURANCE -> CAT_INSURANCE_EN
            CAT_HEALTHCARE -> CAT_HEALTHCARE_EN
            CAT_EDUCATION -> CAT_EDUCATION_EN
            CAT_UTILITIES -> CAT_UTILITIES_EN
            CAT_LEGAL -> CAT_LEGAL_EN
            CAT_NOTIFICATION -> CAT_NOTIFICATION_EN
            CAT_CHARITY -> CAT_CHARITY_EN
            CAT_TRAVEL -> CAT_TRAVEL_EN
            CAT_SECURITY -> CAT_SECURITY_EN
            else -> CAT_UNKNOWN_EN
        }
    }

    private fun buildCategoryMap(): Map<String, CategoryKeywords> {
        return mapOf(
            CAT_BANKING to CategoryKeywords(
                weight = 1.1f,
                mainKeywords = listOf(
                    "بانک", "حساب", "واریز", "برداشت", "موجودی",
                    "کارت", "تراکنش", "پرداخت", "ساتنا", "پایا",
                    "شتاب", "شبا", "وام", "قسط", "سپرده",
                    "اعتبار", "تسهیلات", "سود", "چک", "رمز پویا",
                    "bank", "account", "deposit", "withdrawal",
                    "زرین‌پال", "آسان‌پرداخت", "به‌پرداخت",
                    "سامان", "پاسارگاد", "ملت", "ملی", "صادرات",
                    "سپه", "تجارت", "مسکن", "کشاورزی", "صنعت و معدن",
                    "توسعه صادرات", "رفاه", "اقتصاد نوین", "پارسیان",
                    "قرض‌الحسنه", "رسالت", "مهر", "آینده", "شهر",
                    "خاورمیانه", "سرمایه", "کارآفرین"
                ),
                subCategoryKeywords = mapOf(
                    "واریز" to listOf("واریز", "افزایش موجودی", "شارژ"),
                    "برداشت" to listOf("برداشت", "کاهش موجودی", "برداشت وجه"),
                    "خرید" to listOf("خرید", "پرداخت موفق", "پایانه فروش"),
                    "رمز پویا" to listOf("رمز پویا", "رمز یکبار مصرف"),
                    "وام" to listOf("وام", "تسهیلات", "تقسیط"),
                    "کارت به کارت" to listOf("کارت به کارت", "انتقال وجه")
                ),
                exclusionKeywords = listOf("بیمه", "تخفیف", "جشنواره")
            ),

            CAT_AUTHENTICATION to CategoryKeywords(
                weight = 1.0f,
                mainKeywords = listOf(
                    "رمز عبور", "رمز یکبار مصرف", "کد تایید", "کد فعال‌سازی",
                    "احراز هویت", "ورود", "ثبت نام", "عضویت",
                    "otp", "verification", "login",
                    "تایید شماره", "کد ورود", "بازیابی رمز",
                    "تغییر رمز", "فعال‌سازی", "کد امنیتی"
                ),
                subCategoryKeywords = mapOf(
                    "ورود" to listOf("ورود", "لاگین", "login"),
                    "ثبت نام" to listOf("ثبت نام", "عضویت", "register"),
                    "بازیابی" to listOf("بازیابی", "فراموشی", "بازنشانی"),
                    "تایید" to listOf("تایید", "تأیید", "verify")
                )
            ),

            CAT_ADVERTISING to CategoryKeywords(
                weight = 0.9f,
                mainKeywords = listOf(
                    "تخفیف", "حراج", "فروش ویژه", "جشنواره",
                    "پیشنهاد ویژه", "هدیه", "قرعه‌کشی", "برنده",
                    "تخفیف ویژه", "کد تخفیف", "ارسال رایگان",
                    "محصول جدید", "معرفی", "بازگشایی",
                    "فرصت استثنایی", "ویژه", "مناسبتی"
                ),
                subCategoryKeywords = mapOf(
                    "تخفیف" to listOf("تخفیف", "کد تخفیف", "off", "discount"),
                    "جشنواره" to listOf("جشنواره", "festival", "کمپین"),
                    "قرعه‌کشی" to listOf("قرعه‌کشی", "برنده", "جایزه", "شانس"),
                    "معرفی محصول" to listOf("محصول جدید", "معرفی", "رونمایی")
                ),
                exclusionKeywords = listOf("رمز", "تایید", "پرداخت", "بانک")
            ),

            CAT_SHOPPING to CategoryKeywords(
                weight = 0.8f,
                mainKeywords = listOf(
                    "سفارش", "خرید", "فروشگاه", "دیجی‌کالا",
                    "ترب", "اسنپ‌مارکت", "باسلام", "ایمالز",
                    "شیپور", "دیوار", "ترب", "باما",
                    "مرسوله", "ارسال", "تحویل", "بسته",
                    "کالا", "سبد خرید", "فاکتور",
                    "دیجی", "اسنپ", "کالا"
                ),
                subCategoryKeywords = mapOf(
                    "سفارش" to listOf("سفارش", "ثبت سفارش", "شماره سفارش"),
                    "ارسال" to listOf("ارسال", "تحویل", "دریافت کالا"),
                    "بازگشت" to listOf("مرجوعی", "بازگشت کالا", "عودت")
                )
            ),

            CAT_GOVERNMENT to CategoryKeywords(
                weight = 1.0f,
                mainKeywords = listOf(
                    "دولت", "وزارت", "سازمان", "ثبت احوال",
                    "شهرداری", "فرمانداری", "استانداری",
                    "مالیات", "دارایی", "گمرک",
                    "دادگستری", "قوه", "ریاست جمهوری",
                    "نظام وظیفه", "پلیس", "راهور",
                    "تأمین اجتماعی", "بهداشت", "وزارت بهداشت",
                    "سجام", "شاهکار", "دولت همراه",
                    "ثنا", "عدل", "قضایی", "دادگاه",
                    "پست", "شرکت پست", "پست پیشتاز"
                ),
                subCategoryKeywords = mapOf(
                    "مالیات" to listOf("مالیات", "دارایی", "مودیان"),
                    "ثبت احوال" to listOf("ثبت احوال", "شناسنامه", "کارت ملی"),
                    "قضایی" to listOf("دادگستری", "دادگاه", "ثنا", "اخطاریه"),
                    "شهرداری" to listOf("شهرداری", "عوارض", "شهر"),
                    "پلیس" to listOf("پلیس", "راهور", "تخلف", "جریمه"),
                    "تأمین اجتماعی" to listOf("تأمین اجتماعی", "بیمه", "بازنشستگی")
                )
            ),

            CAT_TELECOM to CategoryKeywords(
                weight = 0.9f,
                mainKeywords = listOf(
                    "همراه اول", "ایرانسل", "رایتل", "مخابرات",
                    "اینترنت", "شارژ", "بسته", "دیتا",
                    "آنتن", "تلفن", "خط", "سیم‌کارت",
                    "mci", "irancell", "rightel",
                    "همراه", "هم‌راه", "اپراتور", "تعرفه",
                    "صورتحساب", "قبض تلفن", "تلفن ثابت",
                    "شاتل", "آسیاتک", "پارس", "های‌وب",
                    "مبین", "نت", "فیبر", "ADSL"
                ),
                subCategoryKeywords = mapOf(
                    "شارژ" to listOf("شارژ", "اعتبار", "charge"),
                    "بسته اینترنت" to listOf("اینترنت", "دیتا", "حجم", "بسته"),
                    "قبض" to listOf("قبض", "صورتحساب", "بدهی"),
                    "تعرفه" to listOf("تعرفه", "قیمت", "هزینه")
                )
            ),

            CAT_TRANSPORT to CategoryKeywords(
                weight = 0.8f,
                mainKeywords = listOf(
                    "اسنپ", "تپسی", "ماکسیم", "تاکسی",
                    "اتوبوس", "مترو", "قطار", "هواپیما",
                    "پرواز", "بلیط", "بلیت", "سفر",
                    "پیک", "پست", "باربری", "حمل",
                    "پیشتاز", "محموله", "مرسوله پستی",
                    "snapp", "tapsi"
                ),
                subCategoryKeywords = mapOf(
                    "تاکسی اینترنتی" to listOf("اسنپ", "تپسی", "ماکسیم"),
                    "پست" to listOf("پست", "پیشتاز", "مرسوله", "رهگیری"),
                    "بلیط" to listOf("بلیط", "بلیت", "پرواز", "قطار"),
                    "پیک" to listOf("پیک", "ارسال", "تحویل فوری")
                )
            ),

            CAT_INSURANCE to CategoryKeywords(
                weight = 0.9f,
                mainKeywords = listOf(
                    "بیمه", "بیمه‌گر", "خسارت", "غرامت",
                    "شخص ثالث", "بدنه", "درمان",
                    "تکمیلی", "عمر", "مسئولیت",
                    "بیمه ایران", "بیمه آسیا", "بیمه دانا",
                    "بیمه البرز", "بیمه پاسارگاد", "بیمه معلم",
                    "بیمه نوین", "بیمه سامان", "بیمه کارآفرین",
                    "بیمه دی", "بیمه کوثر", "بیمه رازی",
                    "بیمه سینا", "بیمه ملت", "بیمه اتکایی",
                    "بیمه سرمد", "بیمه تعاون"
                ),
                subCategoryKeywords = mapOf(
                    "شخص ثالث" to listOf("شخص ثالث", "ثالث", "ماشین"),
                    "درمان" to listOf("درمان", "تکمیلی", "پزشکی"),
                    "عمر" to listOf("عمر", "زندگی", "سرمایه‌گذاری"),
                    "خسارت" to listOf("خسارت", "غرامت", "پرداخت خسارت")
                )
            ),

            CAT_HEALTHCARE to CategoryKeywords(
                weight = 0.8f,
                mainKeywords = listOf(
                    "پزشک", "بیمارستان", "درمانگاه", "کلینیک",
                    "دکتر", "دارو", "داروخانه", "نسخه",
                    "آزمایشگاه", "پرستار", "جراحی",
                    "ویزیت", "نوبت", "مطب",
                    "سلامت", "بهداشت", "درمان",
                    "واکسن", "کرونا", "تزریق"
                ),
                subCategoryKeywords = mapOf(
                    "نوبت" to listOf("نوبت", "ویزیت", "وقت ملاقات"),
                    "داروخانه" to listOf("داروخانه", "دارو", "نسخه"),
                    "آزمایشگاه" to listOf("آزمایشگاه", "آزمایش", "جواب"),
                    "واکسن" to listOf("واکسن", "واکسیناسیون", "تزریق")
                )
            ),

            CAT_EDUCATION to CategoryKeywords(
                weight = 0.8f,
                mainKeywords = listOf(
                    "آموزش", "دانشگاه", "مدرسه", "استاد",
                    "دانشجو", "دانش‌آموز", "کلاس", "ثبت نام",
                    "شهریه", "کارنامه", "امتحان", "نمره",
                    "آزمون", "کنکور", "پذیرش", "فارغ‌التحصیل",
                    "موسسه", "آموزشگاه", "دوره", "گواهینامه",
                    "علمی", "تحصیل", "پژوهش"
                ),
                subCategoryKeywords = mapOf(
                    "ثبت نام" to listOf("ثبت نام", "پذیرش", "admission"),
                    "شهریه" to listOf("شهریه", "پرداخت شهریه", "شهریه"),
                    "نمره" to listOf("نمره", "کارنامه", "نتیجه"),
                    "آزمون" to listOf("آزمون", "کنکور", "امتحان")
                )
            ),

            CAT_UTILITIES to CategoryKeywords(
                weight = 0.8f,
                mainKeywords = listOf(
                    "قبض", "آب", "برق", "گاز", "تلفن",
                    "سازمان آب", "توانیر", "شرکت گاز",
                    "پرداخت قبض", "قطعی", "مصرف",
                    "کنتور", "اشتراک", "مشترک",
                    "پسماند", "بازیافت", "فاضلاب"
                ),
                subCategoryKeywords = mapOf(
                    "آب" to listOf("آب", "آبفا", "فاضلاب"),
                    "برق" to listOf("برق", "توانیر", "کنتور برق"),
                    "گاز" to listOf("گاز", "شرکت گاز", "کنتور گاز"),
                    "تلفن" to listOf("تلفن ثابت", "مخابرات", "قبض تلفن")
                )
            ),

            CAT_LEGAL to CategoryKeywords(
                weight = 0.9f,
                mainKeywords = listOf(
                    "وکیل", "دادگاه", "دادسرا", "قضایی",
                    "اخطاریه", "دادخواست", "شکایت", "لایحه",
                    "اجرائیه", "حکم", "محکوم", "محکمه",
                    "حقوقی", "کیفری", "جزایی", "مدنی",
                    "ثبت اسناد", "دفترخانه", "سردفتر"
                ),
                subCategoryKeywords = mapOf(
                    "اخطاریه" to listOf("اخطاریه", "اخطار", "ابلاغ"),
                    "دادگاه" to listOf("دادگاه", "دادسرا", "شعبه"),
                    "ثبت" to listOf("ثبت اسناد", "دفترخانه", "سند")
                )
            ),

            CAT_NOTIFICATION to CategoryKeywords(
                weight = 0.6f,
                mainKeywords = listOf(
                    "اطلاع‌رسانی", "اطلاعیه", "خبر", "اعلام",
                    "یادآوری", "تغییر", "به‌روزرسانی",
                    "توجه", "قابل توجه", "بدینوسیله",
                    "مشترک گرامی", "کاربر گرامی",
                    "همراه گرامی", "مشتری گرامی",
                    "نسخه جدید", "آپدیت", "بروزرسانی"
                ),
                subCategoryKeywords = mapOf(
                    "یادآوری" to listOf("یادآوری", "فراموش نکنید", "یادتان"),
                    "اطلاعیه" to listOf("اطلاعیه", "اعلام", "بخشنامه"),
                    "تغییر" to listOf("تغییر", "به‌روزرسانی", "آپدیت")
                )
            ),

            CAT_CHARITY to CategoryKeywords(
                weight = 0.7f,
                mainKeywords = listOf(
                    "خیریه", "کمک", "اهدا", "نیکوکاری",
                    "محرومان", "نیازمندان", "زلزله", "سیل",
                    "کمیته امداد", "بهزیستی", "هلال احمر",
                    "محک", "مهرانه", "خیریه",
                    "همدلی", "نوع‌دوستی", "بشر دوستانه"
                ),
                subCategoryKeywords = mapOf(
                    "کمک نقدی" to listOf("کمک", "اهدا", "واریز"),
                    "بحران" to listOf("زلزله", "سیل", "بحران")
                )
            ),

            CAT_TRAVEL to CategoryKeywords(
                weight = 0.7f,
                mainKeywords = listOf(
                    "هتل", "مسافرت", "تور", "گردشگری",
                    "اقامتگاه", "ویلا", "سوئیت",
                    "رزرو", "هواپیما", "پرواز",
                    "جهانگردی", "ایرانگردی", "سفرنامه",
                    "علی‌بابا", "فلای", "همسفر", "هتل"
                ),
                subCategoryKeywords = mapOf(
                    "هتل" to listOf("هتل", "اقامت", "اتاق"),
                    "تور" to listOf("تور", "گردشگری", "مسافرت"),
                    "پرواز" to listOf("پرواز", "هواپیما", "بلیط")
                )
            ),

            CAT_SECURITY to CategoryKeywords(
                weight = 1.0f,
                mainKeywords = listOf(
                    "امنیت", "هشدار", "مسدود", "غیرمجاز",
                    "تلاش برای ورود", "دسترسی",
                    "فعالیت مشکوک", "ورود ناموفق",
                    "تغییر رمز", "بازیابی رمز", "گزارش امنیتی",
                    "مسدودیت", "فیشینگ", "کلاهبرداری"
                ),
                subCategoryKeywords = mapOf(
                    "ورود" to listOf("ورود", "دسترسی", "login"),
                    "مسدودی" to listOf("مسدود", "block", "غیرفعال"),
                    "هشدار" to listOf("هشدار", "alert", "توجه")
                )
            )
        )
    }
}