package com.smsintelligence.core.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Utility functions for formatting data for Persian RTL display.
 */
object PersianUtils {

    private val persianLocale = Locale("fa", "IR")
    private val numberFormat = NumberFormat.getNumberInstance(persianLocale)

    /**
     * Format a number with Persian digits and separators.
     */
    fun formatNumber(number: Long): String {
        return numberFormat.format(number)
    }

    fun formatNumber(number: Int): String {
        return numberFormat.format(number.toLong())
    }

    /**
     * Format a timestamp to Persian date string.
     */
    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", persianLocale)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Tehran")
        return toPersianDigits(sdf.format(Date(timestamp)))
    }

    /**
     * Format a timestamp to Persian date only (no time).
     */
    fun formatDateOnly(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", persianLocale)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Tehran")
        return toPersianDigits(sdf.format(Date(timestamp)))
    }

    /**
     * Convert English digits to Persian digits.
     */
    fun toPersianDigits(text: String): String {
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return text.map { c ->
            if (c.isDigit()) persianDigits[c.digitToInt()] else c
        }.joinToString("")
    }

    /**
     * Get a human-readable file size.
     */
    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_000_000 -> String.format(persianLocale, "%.1f MB", bytes / 1_000_000.0)
            bytes >= 1_000 -> String.format(persianLocale, "%.1f KB", bytes / 1_000.0)
            else -> "$bytes B"
        }
    }

    /**
     * Get the Persian name for a sender type.
     */
    fun getSenderTypePersianName(type: String): String {
        return when (type) {
            "PERSONAL" -> "شخصی"
            "ORGANIZATIONAL_NUMERIC" -> "سازمانی عددی"
            "SHORT_CODE" -> "کد کوتاه"
            "FIXED_LINE" -> "خط ثابت"
            "ALPHANUMERIC" -> "حرفی-عددی"
            "UNKNOWN" -> "نامشخص"
            else -> type
        }
    }

    /**
     * Get the Persian name for a sender format.
     */
    fun getSenderFormatPersianName(format: String): String {
        return when (format) {
            "MOBILE_IRAN" -> "موبایل ایران"
            "MOBILE_INTERNATIONAL" -> "موبایل بین‌المللی"
            "NUMERIC_1000" -> "سازمانی ۱۰۰۰"
            "NUMERIC_2000" -> "سازمانی ۲۰۰۰"
            "NUMERIC_3000" -> "سازمانی ۳۰۰۰"
            "NUMERIC_5000" -> "سازمانی ۵۰۰۰"
            "NUMERIC_9000" -> "سازمانی ۹۰۰۰"
            "NUMERIC_OTHER" -> "عددی سایر"
            "SHORT_CODE" -> "کد کوتاه"
            "ALPHANUMERIC" -> "حرفی-عددی"
            "FIXED_LINE" -> "خط ثابت"
            "UNKNOWN" -> "نامشخص"
            else -> format
        }
    }

    /**
     * Human readable label for the action/advertising dimension.
     */
    fun getEngagementTypePersianName(type: String): String {
        return when (type) {
            "ACTION_BASED" -> "کاربرمحور"
            "ADVERTISING" -> "تبلیغاتی"
            "INFORMATIONAL" -> "اطلاع‌رسانی"
            "MIXED" -> "ترکیبی"
            else -> "نامشخص"
        }
    }

    /**
     * Get Persian name for verification status.
     */
    fun getVerificationStatusPersianName(status: String): String {
        return when (status) {
            "VERIFIED" -> "تأیید شده"
            "UNVERIFIED" -> "تأیید نشده"
            "REVIEWED" -> "بازبینی شده"
            "CORRECTED" -> "اصلاح شده"
            else -> status
        }
    }
}