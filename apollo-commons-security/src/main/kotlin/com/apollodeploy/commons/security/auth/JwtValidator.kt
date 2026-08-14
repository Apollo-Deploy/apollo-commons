package com.apollodeploy.commons.security.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import com.auth0.jwt.interfaces.DecodedJWT
import com.auth0.jwt.interfaces.JWTVerifier

/**
 * Thin wrapper around the Auth0 JWT library for HS256 session-token verification.
 *
 * Produces a [DecodedJWT] on success or null on any verification failure —
 * callers never need to catch [JWTVerificationException].
 *
 * ## Usage
 * ```kotlin
 * val validator = JwtValidator.hs256(sessionSecret)
 * val decoded   = validator.verify(rawJwt) ?: return null
 * val orgId     = decoded.getClaim("session").asMap()["activeOrganizationId"] as? String
 * ```
 */
class JwtValidator private constructor(
    private val verifier: JWTVerifier,
) {
    /**
     * Verifies [token] and returns the decoded JWT, or null on any failure.
     * Never throws.
     */
    fun verify(token: String): DecodedJWT? =
        try {
            verifier.verify(token)
        } catch (_: JWTVerificationException) {
            null
        }

    companion object {
        /**
         * Creates a validator using HMAC-SHA256 with [secret].
         *
         * @param leewaySeconds Clock skew tolerance for `exp`/`nbf` (default 10 s).
         */
        fun hs256(
            secret: String,
            leewaySeconds: Long = 10L,
        ): JwtValidator =
            JwtValidator(
                JWT
                    .require(Algorithm.HMAC256(secret))
                    .acceptLeeway(leewaySeconds)
                    .build(),
            )

        /**
         * Creates a validator using RSA-256 with a PEM-encoded public key.
         * Useful for verifying platform-issued asymmetric tokens.
         */
        fun rs256(publicKeyPem: String): JwtValidator {
            val stripped =
                publicKeyPem
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replace("\\s".toRegex(), "")
            val keyBytes =
                java.util.Base64
                    .getDecoder()
                    .decode(stripped)
            val pubKey =
                java.security.KeyFactory
                    .getInstance("RSA")
                    .generatePublic(java.security.spec.X509EncodedKeySpec(keyBytes))
                    as java.security.interfaces.RSAPublicKey
            return JwtValidator(
                JWT.require(Algorithm.RSA256(pubKey, null)).build(),
            )
        }
    }
}
