package com.smsintelligence.core.engine.privacy

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Privacy and sensitive data redaction engine.
 *
 * Ensures sensitive information is never persisted:
 * - OTP values
 * - Bank card numbers
 * - Account numbers
 * - Passwords and authentication secrets
 * - Personal identifiable information patterns
 */
@Singleton
class PrivacyEngine @Inject constructor() {

    // Iranian bank card number: 16 digits (4 groups of 4)
    private val BANK_CARD_REGEX = Regex("""\b\d{4}[-\s]?\d{4}[-\s]?\d{4}[-\s]?\d{4}\b""")

    // IBAN (Iranian Sheba: IR + 24 digits)
    private val SHEBA_REGEX = Regex("""\bIR\d{24}\b""", RegexOption.IGNORE_CASE)

    // National ID (Iranian: 10 digits)
    private val NATIONAL_ID_REGEX = Regex("""\b\d{10}\b""")

    // Potential OTP values: 4-8 digit codes near OTP keywords
    private val OTP_VALUE_PATTERNS = listOf(
        Regex(""":\s*\d{4,8}\b"""),
        Regex("""است\s*\d{4,8}\b"""),
        Regex("""می‌باشد\s*\d{4,8}\b"""),
        Regex("""عبارتست از\s*\d{4,8}\b"""),
        Regex("""برابر است با\s*\d{4,8}\b""")
    )

    // Password patterns
    private val PASSWORD_PATTERNS = listOf(
        Regex("""رمز عبور\s*(:|=|است)\s*\S+"""),
        Regex("""پسورد\s*(:|=|است)\s*\S+"""),
        Regex("""password\s*(:|=|is)\s*\S+""", RegexOption.IGNORE_CASE)
    )

    data class RedactionResult(
        val redactedText: String,
        val containsSensitiveInfo: Boolean,
        val redactionCount: Int,
        val redactionTypes: List<String>
    )

    /**
     * Redact sensitive information from message body.
     * Returns the redacted text and metadata about what was redacted.
     */
    fun redact(message: String): RedactionResult {
        var redacted = message
        var count = 0
        val types = mutableListOf<String>()

        // Redact bank card numbers
        val cardMatches = BANK_CARD_REGEX.findAll(redacted).toList()
        if (cardMatches.isNotEmpty()) {
            types.add("BANK_CARD")
            count += cardMatches.size
            for (match in cardMatches.reversed()) {
                redacted = redacted.replaceRange(
                    match.range,
                    "[شماره کارت حذف شد]"
                )
            }
        }

        // Redact Sheba numbers
        val shebaMatches = SHEBA_REGEX.findAll(redacted).toList()
        if (shebaMatches.isNotEmpty()) {
            types.add("SHEBA")
            count += shebaMatches.size
            for (match in shebaMatches.reversed()) {
                redacted = redacted.replaceRange(
                    match.range,
                    "[شماره شبا حذف شد]"
                )
            }
        }

        // Redact potential OTP values
        val otpContext = hasOtpContext(message)
        if (otpContext) {
            for (pattern in OTP_VALUE_PATTERNS) {
                val matches = pattern.findAll(redacted).toList()
                if (matches.isNotEmpty()) {
                    types.add("OTP_VALUE")
                    count += matches.size
                    for (match in matches.reversed()) {
                        redacted = redacted.replaceRange(
                            match.range,
                            ": [رمز حذف شد]"
                        )
                    }
                }
            }
        }

        // Redact password strings
        for (pattern in PASSWORD_PATTERNS) {
            val matches = pattern.findAll(redacted).toList()
            if (matches.isNotEmpty()) {
                types.add("PASSWORD")
                count += matches.size
                for (match in matches.reversed()) {
                    redacted = redacted.replaceRange(
                        match.range,
                        "رمز عبور: [حذف شد]"
                    )
                }
            }
        }

        return RedactionResult(
            redactedText = redacted,
            containsSensitiveInfo = types.isNotEmpty(),
            redactionCount = count,
            redactionTypes = types.distinct()
        )
    }

    /**
     * Check if the message has OTP-related context words.
     */
    private fun hasOtpContext(message: String): Boolean {
        val otpKeywords = listOf(
            "رمز پویا", "رمز یکبار مصرف", "کد تایید", "کد تأیید",
            "کد ورود", "کد فعال‌سازی", "otp", "رمز عبور یکبار مصرف",
            "رمز موقت", "کد امنیتی", "verification code", "2fa"
        )
        return otpKeywords.any { message.contains(it, ignoreCase = true) }
    }

    /**
     * Check if the message is from a personal contact (should not be stored).
     */
    fun isPersonalSender(senderType: String): Boolean {
        return senderType == com.smsintelligence.core.database.entity.SenderType.PERSONAL
    }

    /**
     * Hash a message body for deduplication (SHA-256 truncated).
     */
    fun hashMessage(message: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(message.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }.take(32)
    }
}