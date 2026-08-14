package com.apollodeploy.commons.core.error

abstract class DomainException(
    val code: ErrorCode,
    message: String? = null,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
