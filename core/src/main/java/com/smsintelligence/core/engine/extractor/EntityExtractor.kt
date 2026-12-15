package com.smsintelligence.core.engine.extractor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extracts structured information from SMS message bodies.
 *
 * Extracts:
 * - URLs and domains
 * - Phone numbers appearing in message
 * - OTP presence (boolean only, NEVER values)
 * - Tracking codes, order IDs, transaction references
 */
@Singleton
class EntityExtractor @Inject constructor() {

    // URL regex patterns
    private val URL_REGEX = Regex(
        """(https?://[^\s<>"{}|\\^`\[\]]+|www\.[^\s<>"{}|\\^`\[\]]+)""",
        RegexOption.IGNORE_CASE
    )

    // IP address URL
    private val IP_URL_REGEX = Regex(
        """https?://\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}(:\d+)?(/[^\s]*)?"""
    )

    // Shortened URL services
    private val SHORTENERS = setOf(
        "bit.ly", "goo.gl", "t.co", "ow.ly", "tinyurl.com",
        "is.gd", "buff.ly", "shrtco.de", "cutt.ly", "shorturl.at",
        "b2n.ir", "yooz.ir", "yon.ir", "vrgl.ir"
    )

    // Phone number patterns (appearing in message body)
    private val PHONE_REGEX = Regex(
        """(09\d{9}|0[1-8]\d{8,9}|\+98\d{10}|\+[1-9]\d{6,14})"""
    )

    // OTP detection patterns
    private val OTP_PATTERNS = listOf(
        Regex("""رمز (?:یکبار مصرف|پویا|تایید|ورود|فعال‌سازی)"""),
        Regex("""کد (?:تایید|ورود|فعال‌سازی|تأیید|امنیتی)"""),
        Regex("""رمز عبور (?:یکبار مصرف|موقت)"""),
        Regex("""\bOTP\b""", RegexOption.IGNORE_CASE),
        Regex("""\bone.?time.?password\b""", RegexOption.IGNORE_CASE),
        Regex("""\bverification\s*code\b""", RegexOption.IGNORE_CASE),
        Regex("""\b2FA\b"""),
        Regex("""\bsecurity\s*code\b""", RegexOption.IGNORE_CASE),
        Regex("""کد \d{4,6}"""),
        Regex("""رمز \d{4,6}""")
    )

    // Order/tracking ID patterns
    private val ORDER_ID_PATTERNS = listOf(
        Regex("""شماره (?:سفارش|پیگیری|رهگیری)\s*[:：]?\s*([\d\-A-Za-z]+)"""),
        Regex("""کد (?:رهگیری|پیگیری|سفارش)\s*[:：]?\s*([\d\-A-Za-z]+)"""),
        Regex("""(?:order|tracking|reference)\s*(?:#|id|no|number)?\s*[:：]?\s*([\d\-A-Za-z]+)""", RegexOption.IGNORE_CASE),
        Regex("""ش\.?\s*پ\.?\s*[:：]?\s*(\d+)""")
    )

    // Transaction reference patterns
    private val TRANSACTION_PATTERNS = listOf(
        Regex("""شماره (?:پیگیری|ارجاع|تراکنش)\s*[:：]?\s*(\d+)"""),
        Regex("""کد (?:پیگیری|ارجاع)\s*[:：]?\s*(\d+)"""),
        Regex("""(?:reference|ref)\s*(?:#|no|id)?\.?\s*[:：]?\s*(\d+)""", RegexOption.IGNORE_CASE),
        Regex("""\bRN\d+\b""", RegexOption.IGNORE_CASE)
    )

    data class ExtractionResult(
        val containsOtp: Boolean,
        val containsPhone: Boolean,
        val containsUrl: Boolean,
        val urls: List<ExtractedUrlData>,
        val phoneNumbers: List<String>,
        val trackingCodes: List<String>,
        val orderIds: List<String>,
        val transactionRefs: List<String>
    )

    data class ExtractedUrlData(
        val originalUrl: String,
        val normalizedDomain: String,
        val isShortened: Boolean,
        val isIpAddress: Boolean
    )

    /**
     * Extract all entities from a message.
     */
    fun extract(message: String): ExtractionResult {
        val urls = extractUrls(message)
        val phoneNumbers = extractPhoneNumbers(message)
        val containsOtp = detectOtp(message)
        val trackingCodes = extractTrackingCodes(message)
        val orderIds = extractOrderIds(message)
        val transactionRefs = extractTransactionRefs(message)

        return ExtractionResult(
            containsOtp = containsOtp,
            containsPhone = phoneNumbers.isNotEmpty(),
            containsUrl = urls.isNotEmpty(),
            urls = urls,
            phoneNumbers = phoneNumbers,
            trackingCodes = trackingCodes,
            orderIds = orderIds,
            transactionRefs = transactionRefs
        )
    }

    /**
     * Extract all URLs from message, including normalization.
     */
    fun extractUrls(message: String): List<ExtractedUrlData> {
        return URL_REGEX.findAll(message).mapNotNull { match ->
            val url = match.value.trim().trimEnd('.', ',', ';', ':', ')', ']')
            if (url.length < 5) return@mapNotNull null

            val domain = extractDomain(url)
            val isIp = IP_URL_REGEX.matches(url)
            val isShortened = SHORTENERS.any { domain.contains(it, ignoreCase = true) }

            ExtractedUrlData(
                originalUrl = url,
                normalizedDomain = domain,
                isShortened = isShortened,
                isIpAddress = isIp
            )
        }.toList().distinctBy { it.originalUrl }
    }

    /**
     * Extract domain name from a URL.
     */
    fun extractDomain(url: String): String {
        return try {
            val withoutProtocol = url.replace(Regex("^https?://"), "")
            val domain = withoutProtocol.split("/").firstOrNull() ?: ""
            val withoutPort = domain.split(":").firstOrNull() ?: ""
            withoutPort.lowercase().trim()
        } catch (e: Exception) {
            url
        }
    }

    /**
     * Extract phone numbers appearing in message body.
     */
    fun extractPhoneNumbers(message: String): List<String> {
        return PHONE_REGEX.findAll(message)
            .map { it.value.trim() }
            .toList()
            .distinct()
    }

    /**
     * Detect presence of OTP (never returns the actual OTP value).
     */
    fun detectOtp(message: String): Boolean {
        for (pattern in OTP_PATTERNS) {
            if (pattern.containsMatchIn(message)) {
                return true
            }
        }
        return false
    }

    /**
     * Extract tracking codes.
     */
    fun extractTrackingCodes(message: String): List<String> {
        return extractWithPatterns(message, listOf(
            Regex("""شماره (?:پیگیری|رهگیری)\s*[:：]?\s*(\d{5,30})"""),
            Regex("""کد (?:رهگیری|پیگیری)\s*[:：]?\s*(\d{5,30})"""),
            Regex("""رهگیری\s*[:：]?\s*(\d{5,30})""")
        ))
    }

    /**
     * Extract order IDs.
     */
    fun extractOrderIds(message: String): List<String> {
        return extractWithPatterns(message, listOf(
            Regex("""شماره سفارش\s*[:：]?\s*([\d\-A-Za-z]{3,20})"""),
            Regex("""سفارش\s*[:：]?\s*([\d\-A-Za-z]{3,20})"""),
            Regex("""(?:order|ORD)\s*[:：#]?\s*([\d\-A-Za-z]{3,20})""", RegexOption.IGNORE_CASE)
        ))
    }

    /**
     * Extract transaction references.
     */
    fun extractTransactionRefs(message: String): List<String> {
        return extractWithPatterns(message, listOf(
            Regex("""شماره پیگیری\s*[:：]?\s*(\d{5,30})"""),
            Regex("""کد پیگیری\s*[:：]?\s*(\d{5,30})"""),
            Regex("""شماره ارجاع\s*[:：]?\s*(\d{5,30})"""),
            Regex("""(?:ref|reference)\s*[:：#]?\s*(\d{5,30})""", RegexOption.IGNORE_CASE)
        ))
    }

    private fun extractWithPatterns(message: String, patterns: List<Regex>): List<String> {
        val results = mutableListOf<String>()
        for (pattern in patterns) {
            pattern.findAll(message).forEach { match ->
                match.groupValues.getOrNull(1)?.let { value ->
                    if (value.isNotBlank() && value.length in 3..30) {
                        results.add(value.trim())
                    }
                }
            }
        }
        return results.distinct()
    }
}