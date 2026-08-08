package com.apollodeploy.commons.core.error

/**
 * Sealed hierarchy of typed domain exceptions.
 *
 * Every exception carries a typed [ErrorCode] (not a raw string), so the HTTP
 * status and retryability flag are always co-located with the code definition.
 *
 * ## Usage
 *
 * Throw a concrete subtype; the Ktor StatusPages handler in
 * `apollo-commons-errors` maps it to an [ErrorEnvelope] automatically:
 *
 * ```kotlin
 * throw NotFoundException(DeployErrors.ManifestNotFound, "Manifest $id not found")
 * throw ValidationException(
 *     code    = CommonErrors.ValidationFailed,
 *     message = "Request validation failed",
 *     fields  = listOf(FieldError("name", "must not be blank")),
 * )
 * ```
 *
 * Catching by supertype lets you handle all domain errors generically:
 *
 * ```kotlin
 * try { ... }
 * catch (e: DomainException) { logger.warn("domain error: {}", e.code) }
 * ```
 */
sealed class DomainException(
    val code: ErrorCode,
    message: String,
    val details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : RuntimeException(message, cause) {

    /** The HTTP status integer from [code]. Available without a Ktor import. */
    val httpStatus: Int get() = code.httpStatus

    /** Whether the caller should retry this request. */
    val retryable: Boolean get() = code.retryable
}

// ── Concrete subtypes ─────────────────────────────────────────────────────────

/** HTTP 401 — caller is not authenticated. */
class UnauthorizedException(
    code: ErrorCode = CommonErrors.Unauthorized,
    message: String = "Authentication required",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/** HTTP 403 — caller is authenticated but lacks permission. */
class ForbiddenException(
    code: ErrorCode = CommonErrors.Forbidden,
    message: String = "You do not have permission to perform this action",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/** HTTP 404 — the requested resource does not exist. */
class NotFoundException(
    code: ErrorCode = CommonErrors.NotFound,
    message: String = "Resource not found",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/** HTTP 409 — the operation conflicts with current state. */
class ConflictException(
    code: ErrorCode = CommonErrors.Conflict,
    message: String = "The request conflicts with current state",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/**
 * HTTP 422 — one or more request fields failed validation.
 *
 * @param fields Structured per-field violation list, included in
 *   [ErrorEnvelope.details] under the key `"fields"`.
 */
class ValidationException(
    code: ErrorCode = CommonErrors.ValidationFailed,
    message: String = "Validation failed",
    val fields: List<FieldError> = emptyList(),
    cause: Throwable? = null,
) : DomainException(
    code = code,
    message = message,
    details = if (fields.isEmpty()) null else mapOf("fields" to fields.map { it.toMap() }),
    cause = cause,
)

/** HTTP 429 — caller has sent too many requests. */
class RateLimitException(
    code: ErrorCode = CommonErrors.RateLimited,
    message: String = "Too many requests",
    /** Seconds until the rate limit window resets; null when unknown. */
    val retryAfterSeconds: Long? = null,
    cause: Throwable? = null,
) : DomainException(
    code = code,
    message = message,
    details = retryAfterSeconds?.let { mapOf("retryAfterSeconds" to it) },
    cause = cause,
)

/** HTTP 503 — a downstream dependency is unavailable. */
class ServiceUnavailableException(
    code: ErrorCode = CommonErrors.ServiceUnavailable,
    message: String = "Service temporarily unavailable",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/** HTTP 504 — an operation exceeded its time budget. */
class TimeoutException(
    code: ErrorCode = CommonErrors.Timeout,
    message: String = "The operation timed out",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/** HTTP 413 — request payload is too large. */
class PayloadTooLargeException(
    code: ErrorCode = CommonErrors.PayloadTooLarge,
    message: String = "Payload too large",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

/** HTTP 500 — unexpected server-side failure. */
class InternalException(
    code: ErrorCode = CommonErrors.InternalError,
    message: String = "An internal error occurred",
    details: Map<String, Any?>? = null,
    cause: Throwable? = null,
) : DomainException(code, message, details, cause)

// ─── Field-level validation errors ───────────────────────────────────────────

/**
 * A single field-level validation violation.
 *
 * @param field   Dot-path to the offending field, e.g. `"address.postcode"`.
 * @param message Human-readable description of the violation.
 * @param code    Optional machine-readable violation code, e.g. `"too_long"`.
 */
data class FieldError(
    val field: String,
    val message: String,
    val code: String? = null,
) {
    internal fun toMap(): Map<String, Any?> = buildMap {
        put("field", field)
        put("message", message)
        if (code != null) put("code", code)
    }
}

// ─── validate {} DSL ─────────────────────────────────────────────────────────

/**
 * Collects field-level validation violations and throws a [ValidationException]
 * if any are accumulated.
 *
 * ```kotlin
 * validate {
 *     if (body.name.isBlank())  field("name",  "must not be blank")
 *     if (body.email.isBlank()) field("email", "must not be blank")
 *     if (!body.email.contains('@')) field("email", "must be a valid email address")
 * }
 * ```
 *
 * @param errorCode Override the default [CommonErrors.ValidationFailed] code.
 * @param block     Validation logic — call [ValidationScope.field] for each violation.
 * @throws ValidationException when one or more field errors have been collected.
 */
fun validate(
    errorCode: ErrorCode = CommonErrors.ValidationFailed,
    message: String = "Validation failed",
    block: ValidationScope.() -> Unit,
) {
    val scope = ValidationScope()
    scope.block()
    scope.throwIfInvalid(errorCode, message)
}

class ValidationScope {
    private val errors = mutableListOf<FieldError>()

    /** Records a field violation. */
    fun field(field: String, message: String, code: String? = null) {
        errors.add(FieldError(field = field, message = message, code = code))
    }

    /** Records a violation when [condition] is true. */
    fun require(condition: Boolean, field: String, message: String, code: String? = null) {
        if (!condition) field(field, message, code)
    }

    internal fun throwIfInvalid(errorCode: ErrorCode, message: String) {
        if (errors.isNotEmpty()) throw ValidationException(code = errorCode, message = message, fields = errors)
    }
}
