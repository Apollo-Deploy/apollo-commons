package com.apollodeploy.commons.ai

import com.apollodeploy.commons.core.error.DomainException
import com.apollodeploy.commons.core.error.ErrorCode

/** Error codes raised by the AI module. */
object AiErrors {
    val NotConfigured = ErrorCode("ai.not_configured")
    val Timeout = ErrorCode("ai.timeout")
    val InvalidResponse = ErrorCode("ai.invalid_response")
}

/**
 * Failure raised while talking to an LLM provider.
 *
 * Extends [DomainException] so existing Apollo problem handling turns it into
 * an RFC 9457 response without extra wiring.
 */
class AiException(
    code: ErrorCode,
    message: String,
    cause: Throwable? = null,
) : DomainException(code, message, cause)
