package com.apollodeploy.commons.testkit

import com.apollodeploy.commons.security.hmac.HmacSigner

/**
 * Helpers for building valid internal-guard request headers in tests.
 *
 * ## Usage
 * ```kotlin
 * val headers = buildInternalHeaders(
 *     secret    = "test-secret",
 *     method    = "GET",
 *     path      = "/internal/signal/status",
 *     timestamp = 1_718_366_400L,
 * )
 * client.get("/internal/signal/status") {
 *     headers.forEach { (k, v) -> header(k, v) }
 * }
 * ```
 */
object HmacTestHelpers {
    /**
     * Builds the two HMAC guard headers for a test request.
     *
     * @param secret    Shared HMAC secret.
     * @param method    HTTP method, e.g. `"GET"`.
     * @param path      Normalized request path, e.g. `"/internal/signal/status"`.
     * @param timestamp Unix epoch seconds (defaults to current time).
     */
    fun buildInternalHeaders(
        secret: String,
        method: String,
        path: String,
        timestamp: Long = System.currentTimeMillis() / 1000L,
    ): Map<String, String> {
        val signer = HmacSigner(secret)
        val sig = signer.sign("$method\n$path\n$timestamp")
        return mapOf(
            "x-internal-timestamp" to timestamp.toString(),
            "x-internal-signature" to sig,
        )
    }

    /**
     * Builds headers with a deliberately expired timestamp.
     * Useful for asserting that the guard rejects stale requests.
     */
    fun buildExpiredHeaders(
        secret: String,
        method: String,
        path: String,
        ageSecs: Long = 600L, // 10 minutes — well outside the 5-min window
    ): Map<String, String> {
        val ts = System.currentTimeMillis() / 1000L - ageSecs
        return buildInternalHeaders(secret, method, path, ts)
    }

    /**
     * Builds headers with a valid timestamp but a wrong signature.
     * Useful for asserting that the guard rejects tampered requests.
     */
    fun buildTamperedHeaders(
        method: String,
        path: String,
        timestamp: Long = System.currentTimeMillis() / 1000L,
    ): Map<String, String> =
        mapOf(
            "x-internal-timestamp" to timestamp.toString(),
            "x-internal-signature" to "a".repeat(64), // 64 hex chars of garbage
        )
}
