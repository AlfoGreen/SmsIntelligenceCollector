package com.smsintelligence.core.engine.privacy

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Privacy and sensitive data redaction engine.
 *
 * Ensures sensitive information is never persisted:
 * - OTP values
 * - Bank card numbers
 * - IBAN (Sheba) numbers
 * - National IDs
 * - Passwords and authentication secrets
 *
 * Persian/Arabic digits are normalised to ASCII digits before matching, so
 * numbers written with local digits are redacted as well.
 */
@Singleton
class PrivacyEngine @Inject constructor() {

    // Iranian bank card number: 16 digits, optionally grouped with spaces/dashes
    private val BANK_CARD_REGEX = Regex("""(?<!\d)(?:\d{4}[-\s]?){3}\d{4}(?!\d)""")

    // IBAN (Iranian Sheba: IR + 24 digits)
    private val SHEBA_REGEX = Regex("""(?i)\bIR\d{24}\b""")

    // National ID, only when it appears after a clear context word
    private val NATIONAL_ID_CONTEXT_REGEX = Regex(
        """(?i)((?:کد|شناسه|شماره)\s*ملی\s*(?:شما)?\s*[:：=\-]?\s*)(\d{10})(?!\d)"""
    )

    // Strong OTP context phrases
    private val OTP_CONTEXT_KEYWORDS = listOf(
        "رمز پویا", "رمز یکبار مصرف", "رمز یکبارمصرف", "رمز یک بار مصرف",
        "رمز عبور یکبار مصرف", "رمز عبور یکبارمصرف", "رمز عبور یک بار مصرف",
        "رمز موقت", "رمز امنیتی", "رمز یک‌بار مصرف",
        "کد تایید", "کد تأیید", "کد ورود", "کد فعال‌سازی", "کد فعالسازی",
        "کد امنیتی", "کد یکبار مصرف", "کد یکبارمصرف", "کد یک بار مصرف",
        "کد تایید یکبار مصرف", "کد تأیید یکبار مصرف",
        "otp", "one-time password", "one time password", "one-time passcode",
        "verification code", "security code", "login code", "2fa",
        "two-factor", "two factor", "auth code", "authentication code",
        "one-time code", "one time code", "access code", "verify code",
        "confirmation code",
        "رمز عبور",
        "رمز تایید", "رمز تأیید", "رمز ورود",
        "رمز محرمانه", "رمز (محرمانه)",
        "عدد محرمانه", "عدد تایید", "عدد تأیید",
        "تایید ورود", "تأیید ورود",
        "یکباررمز", "یكباررمز", "یک‌باررمز", "یك‌باررمز",
        "یکبار رمز", "یكبار رمز",
        "رمز یکبار", "رمز یكبار", "رمز یک‌بار", "رمز یك‌بار",
        "کد محرمانه", "کد یکبار", "کد یكبار", "کد یک‌بار", "کد یك‌بار",
        "کد فعال سازی", "رمز فعال‌سازی", "رمز فعالسازی",
        "کد دسترسی", "اطلاعات محرمانه",
        "شناسه تایید", "شناسه تأیید", "شناسه ورود", "شناسه محرمانه",
        "تایید هویت", "تأیید هویت",
        "کد احراز هویت", "کد اعتبارسنجی", "کد اطمینان"
    )

    /**
     * Generic context where a code/password word is directly followed by a
     * 4-8 digit token, e.g. "کد 12345", "code is 123456", "PIN: 1234".
     * Wording such as "کد پیگیری 12345678" is intentionally not matched.
     */
    private val OTP_GENERIC_CONTEXT = Regex(
        """(?i)(?:^|[^\p{L}\p{N}])(?:کد|رمز|code|pin|پین|password|پسورد|passcode)\s*(?:[:：=\-]|است|is)?\s*\d{4,8}(?!\d)"""
    )

    // Used to match variants such as "کد فعالسازی" vs "کد فعال‌سازی" and
    // joined forms like "کدفعالسازی". Only whitespace/ZWNJ/hyphens are
    // removed, so words themselves remain comparable.
    private val OTP_SPACE_REGEX = Regex("[\\s\\u200C\\u200D-]")
    private val OTP_CONTEXT_KEYWORDS_COMPACT =
        OTP_CONTEXT_KEYWORDS.map { it.replace(OTP_SPACE_REGEX, "") }

    private val PASSWORD_PATTERNS = listOf(
        Regex("""(?i)(?:رمز\s*عبور|پسورد|password|passcode)\s*(?:شما)?\s*(?:[:：=\-]|است|is)?\s*\S+""")
    )

    // Short numeric tokens that can be an OTP / dynamic password in an OTP
    // message. Digits have already been normalised to ASCII before matching.
    private val OTP_CODE_TOKEN_REGEX = Regex("""(?<!\d)\d{4,8}(?!\d)""")

    // Alphanumeric login/activation codes that contain both letters and
    // digits appear in some OTP messages.
    private val OTP_ALPHANUMERIC_TOKEN_REGEX = Regex(
        """(?<![A-Za-z0-9+/=_-])(?=[A-Za-z0-9+/=_-]{8,})(?=[A-Za-z0-9+/=_-]*[A-Za-z])(?=[A-Za-z0-9+/=_-]*\d)[A-Za-z0-9+/=_-]{8,}(?![A-Za-z0-9+/=_-])"""
    )

    private val OTP_CODE_PLACEHOLDER = "[کد تایید (OTP) حذف شد]"

    // Text markers for bank-account transaction alerts. "مانده" is handled
    // separately because the ordinary phrase "باقی مانده" occurs in ads.
    private val BANK_TRANSACTION_KEYWORDS = listOf(
        "برداشت", "واریز", "تراکنش", "کارت به کارت",
        "انتقال وجه", "شماره پیگیری بانکی", "پرداخت بانکی", "سود کوتاه مدت"
    )

    private val BANK_BALANCE_REGEX = Regex(
        """(?m)^\s*مانده\s*[:：]?\s*\d|موجودی\s*[:：]\s*\d"""
    )

    private val TRANSACTION_NUMBER_REGEX = Regex("""\d[\d,،٬.]*\d|\d\d""")

    // A name introduced by a clear honorific, or placed directly before
    // "جان"/"عزیز". Keep this generic: no real account holder's name may be
    // stored in the source tree.
    private val PERSONAL_NAME_REGEX = Regex(
        """(?i)(?:(?:آقای|آقا|خانم|سرکار\s+خانم|جناب|دکتر|مهندس)\s+[\p{L}\u200C]{2,}(?:\s+[\p{L}\u200C]{2,})?|[\p{L}\u200C]{2,}(?=\s*(?:جان|عزیز)(?:\s|$|[،,.!?؛:])))"""
    )

    // Iranian mobile and landline numbers, with or without the country code
    // (+98 / 0098 / 98), in national or bare form (09..., 9..., 021...).
    // Also covers subscriber numbers written without the leading zero and
    // the 5 to 8 digit service numbers found in the inbox.
    private val PHONE_NUMBER_REGEX = Regex(
        """(?<![A-Za-z0-9_])(?:(?:(?:(?:\+|00)?98[ \t\-]?)?0?9(?:[ \t\-]?\d){9})|0\d{1,3}(?:[ \t\-]?\d){5,8}|9\d{7,8}|096\d{2,3}|[2-8]\d{9}|[2-8]\d{7})(?![A-Za-z0-9_])"""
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
        val normalized = normalizeDigits(message)

        var redacted = normalized
        var count = 0
        val types = mutableListOf<String>()

        // OTP messages: hide only the secret itself. The remaining text keeps
        // the organisation / brand name (for example "کد ورود به «شکن»") so
        // the message can still be attributed to its sender.
        if (hasOtpContext(normalized)) {
            // Alphanumeric codes must be masked before the numeric pass:
            // otherwise a digit run inside an alphanumeric code would be
            // replaced first and leave letter fragments behind.
            val alphanumericCodes = OTP_ALPHANUMERIC_TOKEN_REGEX
                .findAll(redacted)
                .map { it.value }
                .toList()
            if (alphanumericCodes.isNotEmpty()) {
                redacted = OTP_ALPHANUMERIC_TOKEN_REGEX.replace(redacted, OTP_CODE_PLACEHOLDER)
                count += alphanumericCodes.size
                types.add("OTP_CODE")
            }

            val numericCodes = OTP_CODE_TOKEN_REGEX.findAll(redacted).map { it.value }.toList()
            if (numericCodes.isNotEmpty()) {
                redacted = OTP_CODE_TOKEN_REGEX.replace(redacted, OTP_CODE_PLACEHOLDER)
                count += numericCodes.size
                types.add("OTP_CODE")
            }

            if (numericCodes.isEmpty() && alphanumericCodes.isEmpty()) {
                // An OTP context was detected but no code could be isolated.
                // Do not risk persisting the secret: drop the whole body.
                return RedactionResult(
                    redactedText = "[متن پیام حاوی رمز یکبار مصرف حذف شد]",
                    containsSensitiveInfo = true,
                    redactionCount = 1,
                    redactionTypes = listOf("OTP_MESSAGE")
                )
            }
        } else if (isBankTransaction(normalized)) {
            // Bank transaction details (account numbers, amounts, balances)
            // are not kept in the text. The message metadata (sender,
            // category, time, engagement type) still remains.
            return RedactionResult(
                redactedText = "[متن پیام تراکنش بانکی حذف شد]",
                containsSensitiveInfo = true,
                redactionCount = 1,
                redactionTypes = listOf("BANK_TRANSACTION")
            )
        }

        // Redact bank card numbers
        val cardMatches = BANK_CARD_REGEX.findAll(redacted).toList()
        if (cardMatches.isNotEmpty()) {
            types.add("BANK_CARD")
            count += cardMatches.size
            redacted = BANK_CARD_REGEX.replace(redacted, "[شماره کارت حذف شد]")
        }

        // Redact Sheba numbers
        val shebaMatches = SHEBA_REGEX.findAll(redacted).toList()
        if (shebaMatches.isNotEmpty()) {
            types.add("SHEBA")
            count += shebaMatches.size
            redacted = SHEBA_REGEX.replace(redacted, "[شماره شبا حذف شد]")
        }

        // Redact national IDs that are clearly labelled
        val nationalIdMatches = NATIONAL_ID_CONTEXT_REGEX.findAll(redacted).toList()
        if (nationalIdMatches.isNotEmpty()) {
            types.add("NATIONAL_ID")
            count += nationalIdMatches.size
            redacted = NATIONAL_ID_CONTEXT_REGEX.replace(redacted, "$1[کد ملی حذف شد]")
        }

        // Redact password strings
        for (pattern in PASSWORD_PATTERNS) {
            val matches = pattern.findAll(redacted).toList()
            if (matches.isNotEmpty()) {
                types.add("PASSWORD")
                count += matches.size
                redacted = pattern.replace(redacted, "رمز عبور: [حذف شد]")
            }
        }

        // Remove the account holder's name (first name and, when present,
        // the surname) from every stored message.
        val nameMatches = PERSONAL_NAME_REGEX.findAll(redacted).toList()
        if (nameMatches.isNotEmpty()) {
            types.add("PERSONAL_NAME")
            count += nameMatches.size
            redacted = PERSONAL_NAME_REGEX.replace(redacted, "[نام حذف شد]")
        }

        // Remove mobile / landline phone numbers from the message body.
        val phoneMatches = PHONE_NUMBER_REGEX.findAll(redacted).toList()
        if (phoneMatches.isNotEmpty()) {
            types.add("PHONE_NUMBER")
            count += phoneMatches.size
            redacted = PHONE_NUMBER_REGEX.replace(redacted, "[شماره تماس حذف شد]")
        }

        return RedactionResult(
            redactedText = redacted,
            containsSensitiveInfo = types.isNotEmpty(),
            redactionCount = count,
            redactionTypes = types.distinct()
        )
    }

    /**
     * Check if the message has OTP-related context words or a generic
     * "code + digits" shape.
     */
    private fun hasOtpContext(normalizedMessage: String): Boolean {
        if (OTP_CONTEXT_KEYWORDS.any { normalizedMessage.contains(it, ignoreCase = true) }) {
            return true
        }
        // Also accept joined / differently spaced variants, e.g.
        // "کدفعالسازی" or "کد فعالسازی" for "کد فعال‌سازی".
        val compactMessage = normalizedMessage.replace(OTP_SPACE_REGEX, "")
        if (OTP_CONTEXT_KEYWORDS_COMPACT.any { compactMessage.contains(it, ignoreCase = true) }) {
            return true
        }
        return OTP_GENERIC_CONTEXT.containsMatchIn(normalizedMessage)
    }

    /**
     * Is this a bank account transaction alert (withdrawal / deposit /
     * balance / transaction receipt)?
     */
    private fun isBankTransaction(normalizedMessage: String): Boolean {
        val hasKeyword = BANK_TRANSACTION_KEYWORDS.any {
            normalizedMessage.contains(it, ignoreCase = true)
        } || BANK_BALANCE_REGEX.containsMatchIn(normalizedMessage)
        if (!hasKeyword) return false
        return TRANSACTION_NUMBER_REGEX.containsMatchIn(normalizedMessage)
    }

    /**
     * Convert Persian and Arabic digits to ASCII digits so regexes work on
     * messages written with local digits.
     */
    private fun normalizeDigits(text: String): String {
        val result = StringBuilder(text.length)
        for (c in text) {
            val converted = when {
                c in '۰'..'۹' -> '0'.code + (c.code - '۰'.code)
                c in '٠'..'٩' -> '0'.code + (c.code - '٠'.code)
                else -> c.code
            }
            result.append(converted.toChar())
        }
        return result.toString()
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
