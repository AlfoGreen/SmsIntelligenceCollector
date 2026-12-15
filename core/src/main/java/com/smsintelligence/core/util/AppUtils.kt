package com.smsintelligence.core.util

import java.security.MessageDigest

/**
 * General utility functions.
 */
object AppUtils {

    /**
     * Generate a deterministic device ID for sync purposes.
     * Does NOT use hardware identifiers for privacy.
     */
    fun generateDeviceId(): String {
        val randomPart = (1_000_000_000L..9_999_999_999L).random().toString()
        return "SIC-${hashString(randomPart).take(16)}"
    }

    /**
     * Hash a string using SHA-256.
     */
    fun hashString(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    /**
     * Truncate a string to max length with ellipsis.
     */
    fun String.truncate(maxLength: Int): String {
        return if (this.length <= maxLength) this
        else this.take(maxLength - 1) + "…"
    }
}