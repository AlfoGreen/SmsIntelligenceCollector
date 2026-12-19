package com.smsintelligence.core.util

/**
 * Shared text normalisation used by the rule based engines.
 *
 * The same form is applied to messages and to keyword dictionaries so that
 * Persian/Arabic variants (ی/ي، ک/ك، digits, ZWNJ, spacing) match reliably.
 */
object TextNormalizer {

    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private const val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
    private const val ENGLISH_DIGITS = "0123456789"

    fun normalize(text: String): String {
        var result = text
        PERSIAN_DIGITS.forEachIndexed { index, char ->
            result = result.replace(char, ENGLISH_DIGITS[index])
        }
        ARABIC_DIGITS.forEachIndexed { index, char ->
            result = result.replace(char, ENGLISH_DIGITS[index])
        }

        result = result
            .replace('\u200C', ' ')
            .replace("\u200D", "")
            .replace('\u06CC', '\u064A') // Persian yeh -> Arabic yeh
            .replace('\u06A9', '\u0643') // Persian keh -> Arabic kaf
            .replace('\u0649', '\u064A') // Alef maqsura -> yeh
            .replace('\u0629', '\u0647') // Teh marbuta -> heh

        result = result.replace(Regex("\\s+"), " ").trim().lowercase()
        return result
    }
}
