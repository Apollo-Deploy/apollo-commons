package com.apollodeploy.commons.security.webhooks

import com.apollodeploy.commons.security.hmac.ConstantTimeCompare
import com.apollodeploy.commons.security.hmac.HmacSigner

/**
 * Produces and verifies versioned webhook signatures compatible with the
 * Apollo webhook marketplace and any third-party receiver that implements
 * the same scheme.
 *
 * ## Signature format
 * ```
 * v1=<hex-hmac-sha256(secret, "<timestampSec>.<body}")>
 * ```
 *
 * Multiple scheme versions can coexist in a comma-separated header value,
 * allowing zero-downtime secret rotation:
 * ```
 * Webhook-Signature: v1=abc123,v1=def456
 * ```
 *
 * ## Usage
 * ```kotlin
 * val signer = WebhookSigner(secret)
 *
 * // Sender
 * val sig = signer.sign(timestampSec = Instant.now().epochSecond, body = payload)
 * // → "v1=4a3b..."
 *
 * // Receiver
 * val ok = signer.verify(
 *     timestampSec = incomingTimestamp,
 *     body         = rawBody,
 *     signature    = request.headers["Webhook-Signature"]!!,
 *     maxAgeSecs   = 300,
 * )
 * ```
 */
class WebhookSigner(
    secret: String,
) {
    private val signer = HmacSigner(secret)

    /**
     * Produces a `v1=<hex>` signature for [body] at [timestampSec].
     */
    fun sign(
        timestampSec: Long,
        body: String,
    ): String {
        val hex = signer.sign("$timestampSec.$body")
        return "v1=$hex"
    }

    /**
     * Verifies an incoming [signature] header value.
     *
     * Accepts a comma-separated list of `v1=<hex>` tokens so secret rotation
     * works without a flag day.
     *
     * @param maxAgeSecs Max age of the timestamp in seconds (replay protection);
     *   pass 0 to disable age checking (e.g. in tests).
     * @return `true` when at least one token matches.
     */
    fun verify(
        timestampSec: Long,
        body: String,
        signature: String,
        maxAgeSecs: Long = 300L,
        nowSecs: Long = System.currentTimeMillis() / 1000L,
    ): Boolean {
        if (maxAgeSecs > 0 && Math.abs(nowSecs - timestampSec) > maxAgeSecs) return false
        val expected = signer.sign("$timestampSec.$body")
        return signature
            .split(',')
            .map { it.trim() }
            .filter { it.startsWith("v1=") }
            .any { token ->
                ConstantTimeCompare.equals(expected, token.removePrefix("v1="))
            }
    }
}
