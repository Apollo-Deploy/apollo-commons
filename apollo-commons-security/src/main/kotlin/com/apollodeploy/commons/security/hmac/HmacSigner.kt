package com.apollodeploy.commons.security.hmac

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Stateless HMAC-SHA256 signing and constant-time verification utilities.
 *
 * All functions allocate a fresh [Mac] instance per call — the JCA API is
 * not thread-safe for reuse.
 *
 * ## Usage
 * ```kotlin
 * val signer = HmacSigner("my-secret")
 * val sig    = signer.sign("GET\n/internal/status\n1718366400")
 * val valid  = signer.verify("GET\n/internal/status\n1718366400", sig)
 * ```
 */
class HmacSigner(
    private val secret: String,
) {
    private val secretBytes: ByteArray = secret.toByteArray(Charsets.UTF_8)

    /**
     * Computes HMAC-SHA256([payload]) and returns a lowercase hex string.
     */
    fun sign(payload: String): String = mac().doFinal(payload.toByteArray(Charsets.UTF_8)).toHex()

    /**
     * Verifies [signature] against [payload] using constant-time comparison.
     *
     * @param signature Lowercase hex HMAC-SHA256 string.
     */
    fun verify(
        payload: String,
        signature: String,
    ): Boolean {
        val expected = sign(payload)
        return ConstantTimeCompare.equals(expected, signature.lowercase())
    }

    private fun mac(): Mac =
        Mac.getInstance("HmacSHA256").also {
            it.init(SecretKeySpec(secretBytes, "HmacSHA256"))
        }
}

// ─── Standalone extensions for one-off use ───────────────────────────────────

/** Computes HMAC-SHA256(this as key, [payload]) → lowercase hex. */
fun String.hmacSha256Hex(payload: String): String = HmacSigner(this).sign(payload)

/** Verifies an HMAC-SHA256 [signature] against [payload]. */
fun String.hmacSha256Verify(
    payload: String,
    signature: String,
): Boolean = HmacSigner(this).verify(payload, signature)

// ─── Hex encoding ─────────────────────────────────────────────────────────────

private val HEX = "0123456789abcdef".toCharArray()

fun ByteArray.toHex(): String {
    val chars = CharArray(size * 2)
    for (i in indices) {
        val v = this[i].toInt() and 0xFF
        chars[i * 2] = HEX[v ushr 4]
        chars[i * 2 + 1] = HEX[v and 0x0F]
    }
    return String(chars)
}

// ─── SHA-256 ──────────────────────────────────────────────────────────────────

fun ByteArray.sha256(): ByteArray = MessageDigest.getInstance("SHA-256").digest(this)

fun String.sha256Hex(): String = toByteArray(Charsets.UTF_8).sha256().toHex()
