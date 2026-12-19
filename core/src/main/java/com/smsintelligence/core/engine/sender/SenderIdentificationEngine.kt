package com.smsintelligence.core.engine.sender

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Identifies and classifies SMS sender addresses.
 *
 * Classification groups:
 * - PERSONAL: Iranian mobile (09xx), international mobile, conventional personal
 * - ORGANIZATIONAL_NUMERIC: 1000xxx, 2000xxx, 3000xxx, 5000xxx, etc.
 * - SHORT_CODE: Short numeric sender IDs (3-5 digits typically)
 * - FIXED_LINE: Fixed-line/service sender IDs
 * - ALPHANUMERIC: Non-personal alphanumeric senders
 * - UNKNOWN: Cannot confidently classify
 */
@Singleton
class SenderIdentificationEngine @Inject constructor() {

    companion object {
        // Iranian mobile number pattern: 09 followed by 9 digits
        private val IRANIAN_MOBILE_REGEX = Regex("^09\\d{9}$")

        // International mobile (generic, must not match Iranian after normalization)
        private val INTERNATIONAL_REGEX = Regex("^\\+[1-9]\\d{6,14}$")

        // Organizational numeric sender patterns (after normalization: no +98 prefix)
        private val ORG_1000_REGEX = Regex("^1000\\d{6,}$")
        private val ORG_2000_REGEX = Regex("^2000\\d{6,}$")
        private val ORG_3000_REGEX = Regex("^3000\\d{6,}$")
        private val ORG_5000_REGEX = Regex("^5000\\d{6,}$")
        private val ORG_9000_REGEX = Regex("^9000\\d{2,}$")
        // Short service numbers from the 9000 family can arrive with a leading
        // zero (e.g. 090007602 for +9890007602).
        private val SHORT_9000_WITH_ZERO_REGEX = Regex("^0(9000\\d{2,4})$")
        private val ORG_OTHER_NUMERIC = Regex("^[1-9]0{3}\\d{6,}$")

        // Short codes: 3-6 digit numbers
        private val SHORT_CODE_REGEX = Regex("^\\d{3,6}$")

        // Fixed line patterns (starts with 0, area code, then number)
        private val FIXED_LINE_REGEX = Regex("^0[1-8]\\d{8,9}$")

        // Alphanumeric sender: contains at least one letter
        private val ALPHANUMERIC_REGEX = Regex(".*[a-zA-Z\u0600-\u06FF].*")

        // Pure numeric sender
        private val PURE_NUMERIC_REGEX = Regex("^\\+?\\d+$")
    }

    data class SenderIdentificationResult(
        val originalAddress: String,
        val normalizedAddress: String,
        val prefix: String,
        val senderType: String,
        val senderFormat: String,
        val confidenceScore: Float,
        val isPersonal: Boolean
    )

    /**
     * Main identification method.
     */
    fun identify(senderAddress: String): SenderIdentificationResult {
        val normalized = normalizeNumber(senderAddress)
        val type = determineSenderType(normalized)
        val format = determineSenderFormat(normalized, type)

        return SenderIdentificationResult(
            originalAddress = senderAddress,
            normalizedAddress = normalized,
            prefix = extractPrefix(normalized),
            senderType = type,
            senderFormat = format,
            confidenceScore = calculateConfidence(type, format),
            isPersonal = type == com.smsintelligence.core.database.entity.SenderType.PERSONAL
        )
    }

    /**
     * Normalize a sender address:
     * - Convert Persian/Arabic digits to English
     * - Remove whitespace, dashes, parentheses
     * - Strip leading +98 or 98 for Iranian numbers intelligently:
     *   - Mobile (+98912... → 0912...): add leading 0
     *   - Fixed line (+9821... → 021...): add leading 0
     *   - Organizational (+981000... → 1000...): no leading 0 (org numbers start with 1xxx/2xxx/etc.)
     * - Standardize format
     */
    fun normalizeNumber(address: String): String {
        var normalized = convertPersianDigits(address)
        normalized = normalized.trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")

        // Handle +98 (Iranian country code)
        if (normalized.startsWith("+98")) {
            val withoutCode = normalized.substring(3)
            normalized = when {
                // Mobile: 9xx... → 09xx...
                withoutCode.startsWith("9") && withoutCode.length == 10 -> "0$withoutCode"
                // 9000 organizational numbers: keep as-is
                ORG_9000_REGEX.matches(withoutCode) -> withoutCode
                // Organizational: 1000xxx, 2000xxx, etc. (long numbers) → keep as-is
                withoutCode.length >= 11 && withoutCode.first().isDigit() &&
                    withoutCode.first() in '1'..'5' -> withoutCode
                // Fixed line or other: add leading 0
                else -> "0$withoutCode"
            }
        } else if (normalized.startsWith("98") && normalized.length >= 12) {
            // Same logic for 98 prefix without +
            val withoutCode = normalized.substring(2)
            normalized = when {
                withoutCode.startsWith("9") && withoutCode.length == 10 -> "0$withoutCode"
                ORG_9000_REGEX.matches(withoutCode) -> withoutCode
                withoutCode.length >= 11 && withoutCode.first().isDigit() &&
                    withoutCode.first() in '1'..'5' -> withoutCode
                else -> "0$withoutCode"
            }
        }

        // Canonicalise short 9000 numbers that arrive as 09000xxxx.
        val short9000 = SHORT_9000_WITH_ZERO_REGEX.matchEntire(normalized)
        if (short9000 != null) {
            normalized = short9000.groupValues[1]
        }

        return normalized
    }

    /**
     * Determine the sender type based on the normalized number.
     */
    fun determineSenderType(normalized: String): String {
        // Check for alphanumeric first
        if (normalized.any { it.isLetter() }) {
            return com.smsintelligence.core.database.entity.SenderType.ALPHANUMERIC
        }

        // Iranian mobile
        if (isIranianMobile(normalized)) {
            return com.smsintelligence.core.database.entity.SenderType.PERSONAL
        }

        // International mobile
        if (isInternationalMobile(normalized)) {
            return com.smsintelligence.core.database.entity.SenderType.PERSONAL
        }

        // Short codes (3-6 digits)
        if (SHORT_CODE_REGEX.matches(normalized)) {
            return com.smsintelligence.core.database.entity.SenderType.SHORT_CODE
        }

        // Organizational numeric
        if (isOrganizationalNumeric(normalized)) {
            return com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC
        }

        // Fixed line
        if (isFixedLine(normalized)) {
            return com.smsintelligence.core.database.entity.SenderType.FIXED_LINE
        }

        // Other numeric patterns that don't look like personal numbers
        if (PURE_NUMERIC_REGEX.matches(normalized)) {
            if (normalized.length in 7..10 && !normalized.startsWith("09")) {
                return com.smsintelligence.core.database.entity.SenderType.FIXED_LINE
            }
            if (normalized.length > 11 && normalized.startsWith("0")) {
                return com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC
            }
        }

        return com.smsintelligence.core.database.entity.SenderType.UNKNOWN
    }

    /**
     * Determine the specific sender format.
     */
    fun determineSenderFormat(normalized: String, type: String): String {
        if (type == com.smsintelligence.core.database.entity.SenderType.PERSONAL) {
            return if (isIranianMobile(normalized)) {
                com.smsintelligence.core.database.entity.SenderFormat.MOBILE_IRAN
            } else {
                com.smsintelligence.core.database.entity.SenderFormat.MOBILE_INTERNATIONAL
            }
        }

        if (type == com.smsintelligence.core.database.entity.SenderType.SHORT_CODE) {
            return com.smsintelligence.core.database.entity.SenderFormat.SHORT_CODE
        }

        if (type == com.smsintelligence.core.database.entity.SenderType.ALPHANUMERIC) {
            return com.smsintelligence.core.database.entity.SenderFormat.ALPHANUMERIC
        }

        if (type == com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC) {
            return when {
                normalized.startsWith("1000") -> com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_1000
                normalized.startsWith("2000") -> com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_2000
                normalized.startsWith("3000") -> com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_3000
                normalized.startsWith("5000") -> com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_5000
                normalized.startsWith("9000") -> com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_9000
                else -> com.smsintelligence.core.database.entity.SenderFormat.NUMERIC_OTHER
            }
        }

        if (type == com.smsintelligence.core.database.entity.SenderType.FIXED_LINE) {
            return com.smsintelligence.core.database.entity.SenderFormat.FIXED_LINE
        }

        return com.smsintelligence.core.database.entity.SenderFormat.UNKNOWN
    }

    fun isIranianMobile(normalized: String): Boolean {
        return IRANIAN_MOBILE_REGEX.matches(normalized)
    }

    fun isInternationalMobile(normalized: String): Boolean {
        return INTERNATIONAL_REGEX.matches(normalized)
    }

    fun isOrganizationalNumeric(normalized: String): Boolean {
        return ORG_1000_REGEX.matches(normalized) ||
                ORG_2000_REGEX.matches(normalized) ||
                ORG_3000_REGEX.matches(normalized) ||
                ORG_5000_REGEX.matches(normalized) ||
                ORG_9000_REGEX.matches(normalized) ||
                ORG_OTHER_NUMERIC.matches(normalized) ||
                // Fallback: handle leading 0 that may appear from old normalization or unusual formats
                // Example: "010001234567" → treat as "10001234567"
                (normalized.startsWith("0") && normalized.length >= 12 &&
                 normalized[1] in '1'..'9' &&
                 (ORG_1000_REGEX.matches(normalized.substring(1)) ||
                  ORG_2000_REGEX.matches(normalized.substring(1)) ||
                  ORG_3000_REGEX.matches(normalized.substring(1)) ||
                  ORG_5000_REGEX.matches(normalized.substring(1)) ||
                  ORG_9000_REGEX.matches(normalized.substring(1))))
    }

    fun isShortCode(normalized: String): Boolean {
        return SHORT_CODE_REGEX.matches(normalized)
    }

    fun isFixedLine(normalized: String): Boolean {
        return normalized.startsWith("0") &&
                normalized.length >= 10 &&
                normalized[1].isDigit() &&
                normalized[1] != '9' &&
                FIXED_LINE_REGEX.matches(normalized)
    }

    fun isAlphanumeric(address: String): Boolean {
        return address.any { it.isLetter() }
    }

    /**
     * Extract sender prefix (first 4-5 digits for numeric senders).
     */
    fun extractPrefix(normalized: String): String {
        if (normalized.any { it.isLetter() }) return ""
        return when {
            normalized.length >= 5 -> normalized.take(5)
            normalized.length >= 4 -> normalized.take(4)
            else -> normalized
        }
    }

    /**
     * Calculate confidence score for the classification.
     */
    fun calculateConfidence(type: String, format: String): Float {
        return when (type) {
            com.smsintelligence.core.database.entity.SenderType.PERSONAL -> 0.95f
            com.smsintelligence.core.database.entity.SenderType.ORGANIZATIONAL_NUMERIC -> 0.85f
            com.smsintelligence.core.database.entity.SenderType.SHORT_CODE -> 0.90f
            com.smsintelligence.core.database.entity.SenderType.ALPHANUMERIC -> 0.80f
            com.smsintelligence.core.database.entity.SenderType.FIXED_LINE -> 0.70f
            else -> 0.40f
        }
    }

    /**
     * Convert Persian/Arabic digits to English digits.
     */
    private fun convertPersianDigits(text: String): String {
        val persianDigits = charArrayOf('\u06F0', '\u06F1', '\u06F2', '\u06F3',
            '\u06F4', '\u06F5', '\u06F6', '\u06F7', '\u06F8', '\u06F9')
        val arabicDigits = charArrayOf('\u0660', '\u0661', '\u0662', '\u0663',
            '\u0664', '\u0665', '\u0666', '\u0667', '\u0668', '\u0669')

        var result = text
        for (i in 0..9) {
            result = result.replace(persianDigits[i], ('0' + i))
            result = result.replace(arabicDigits[i], ('0' + i))
        }
        return result
    }
}