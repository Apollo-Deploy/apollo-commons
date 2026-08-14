package com.apollodeploy.commons.security.hmac

import java.security.MessageDigest

/**
 * Timing-safe string and byte-array comparison.
 *
 * Uses [MessageDigest.isEqual] which is guaranteed by the JDK to be
 * constant-time regardless of where the first differing byte occurs.
 *
 * ## When to use
 * Always use this when comparing secrets, HMAC signatures, API keys, or
 * any value an attacker could probe timing information from.
 *
 * ## Length leakage
 * Length is NOT hidden — if the lengths differ, the function returns false
 * immediately after a constant-time comparison of the expected value against
 * itself. This prevents early-exit length oracles while still not revealing
 * which position differs.
 */
object ConstantTimeCompare {
    /**
     * Compares two strings in constant time (UTF-8 encoded).
     */
    fun equals(
        a: String,
        b: String,
    ): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        if (aBytes.size != bBytes.size) {
            // Consume equal time; prevent length oracle.
            MessageDigest.isEqual(aBytes, aBytes)
            return false
        }
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    /**
     * Compares two byte arrays in constant time.
     */
    fun equals(
        a: ByteArray,
        b: ByteArray,
    ): Boolean {
        if (a.size != b.size) {
            MessageDigest.isEqual(a, a)
            return false
        }
        return MessageDigest.isEqual(a, b)
    }
}
