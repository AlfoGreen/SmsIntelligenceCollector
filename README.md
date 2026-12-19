# SMS Intelligence Collector — جمع‌آوری اطلاعات پیامکی

<div dir="rtl">

## معرفی پروژه

**SMS Intelligence Collector** یک اپلیکیشن اندرویدی برای جمع‌آوری، شناسایی، نرمال‌سازی، طبقه‌بندی و ذخیره‌سازی پیامک‌های دریافتی از فرستندگان سازمانی، تجاری، دولتی، تبلیغاتی، تراکنشی و خدماتی است.

این اپلیکیشن با رعایت کامل حریم خصوصی کاربران طراحی شده و به پیشبرد پایگاه داده بزرگ اطلاعات فرستندگان پیامکی در ایران کمک می‌کند.

## ویژگی‌های کلیدی

- **شناسایی هوشمند فرستندگان**: تشخیص خودکار شماره‌های شخصی، سازمانی، کدهای کوتاه و فرستندگان حرفی-عددی
- **طبقه‌بندی خودکار پیام‌ها**: ۱۷ دسته‌بندی اصلی با زیرمجموعه‌های متعدد
- **حفظ حریم خصوصی**: عدم ذخیره‌سازی پیامک‌های شخصی، حذف خودکار رمزهای یکبار مصرف و اطلاعات بانکی
- **داشبورد تحلیلی فارسی**: نمایش KPIها، نمودارها و آمارهای جمع‌آوری
- **خروجی داده**: پشتیبانی از فرمت‌های CSV، JSON و XLSX
- **رابط کاربری کاملاً فارسی و RTL**: طراحی شده برای کاربران ایرانی

## پیش‌نیازها

- Android Studio Hedgehog (2023.1.1) یا جدیدتر
- Java 17+
- Android SDK 34+
- Gradle 8.5+

## ساخت و نصب

### ۱. کلون کردن پروژه

```bash
git clone https://github.com/AlfoGreen/SmsIntelligenceCollector.git
cd SmsIntelligenceCollector
```

### ۲. باز کردن در Android Studio

1. Android Studio را باز کنید
2. `File > Open` را انتخاب کنید
3. پوشه `SmsIntelligenceCollector` را انتخاب کنید
4. منتظر بمانید تا Gradle sync کامل شود

### ۳. ساخت APK

```bash
./gradlew assembleDebug
```

فایل APK در مسیر `app/build/outputs/apk/debug/` قرار خواهد گرفت.

### ۴. اجرای تست‌ها

```bash
./gradlew test
```

## معماری

پروژه از معماری **Clean Architecture + MVVM** با رویکرد **Multi-Module** استفاده می‌کند:

```
SmsIntelligenceCollector/
├── app/                          # ماژول اصلی (UI،Navigation،DI)
├── core/                         # هسته مرکزی (Database،Engine،Data)
├── feature-dashboard/            # داشبورد
├── feature-messages/             # مدیریت پیام‌ها
├── feature-senders/              # مدیریت فرستندگان
├── feature-classification/       # دسته‌بندی
├── feature-export/               # خروجی
├── feature-settings/             # تنظیمات
├── feature-sync/                 # همگام‌سازی
└── buildSrc/                     # مدیریت وابستگی‌ها
```

### تکنولوژی‌های استفاده شده

| تکنولوژی | کاربرد |
|-----------|---------|
| Kotlin | زبان برنامه‌نویسی اصلی |
| Jetpack Compose | رابط کاربری |
| Material 3 | طراحی متریال |
| Room Database | پایگاه داده محلی |
| Hilt | تزریق وابستگی |
| Coroutines & Flow | برنامه‌نویسی غیرهمزمان |
| DataStore | ذخیره‌سازی تنظیمات |
| WorkManager | وظایف زمان‌بندی شده |
| Retrofit/OkHttp | ارتباط با سرور (اختیاری) |
| Apache POI | خروجی Excel |

## حریم خصوصی

- پیامک‌های شخصی (شماره‌های 09xx) **هرگز** ذخیره نمی‌شوند
- کدهای یکبار مصرف (OTP) هرگز ذخیره نمی‌شوند؛ متن پیام بدون کد و با نام سازمان فرستنده می‌ماند
- متن تراکنش‌های بانکی (برداشت، واریز، مانده و…) در پایگاه داده ذخیره نمی‌شود
- نام صاحب حساب و شماره‌های تلفن/موبایل از متن پیام‌ها حذف می‌شوند
- شماره کارت‌های بانکی و شبا **حذف** می‌شوند
- داده‌ها به صورت پیش‌فرض **فقط روی دستگاه** باقی می‌مانند
- همگام‌سازی با سرور نیازمند **تأیید صریح کاربر** است
- امکان **حذف کامل داده‌ها** در هر زمان

## مجوزها

| مجوز | دلیل |
|------|------|
| RECEIVE_SMS | دریافت پیامک‌های دریافتی |
| READ_SMS | وارد کردن پیامک‌های تاریخی (اختیاری) |
| INTERNET | همگام‌سازی اختیاری |
| POST_NOTIFICATIONS | نمایش اعلان‌ها |

## نسخه

نسخه ۱.۰.۰

## توسعه‌دهنده

برای مشارکت در توسعه، لطفاً یک Issue یا Pull Request ایجاد کنید.

</div>

---

# SMS Intelligence Collector — English

## Overview

An Android application for collecting, identifying, normalizing, classifying, and storing incoming SMS messages from organizational, commercial, governmental, advertising, transactional, and service-related senders in Iran.

## Quick Start

```bash
# Build the project
./gradlew assembleDebug

# Run tests
./gradlew test
```

## License

Proprietary. All rights reserved.
