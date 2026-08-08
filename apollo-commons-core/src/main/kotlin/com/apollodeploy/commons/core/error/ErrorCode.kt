package com.apollodeploy.commons.core.error

/**
 * Extensible, namespace-safe error code registry.
 *
 * ## The boundary rule
 *
 * [CommonErrors] owns the small set of infrastructure-shaped codes that every
 * Apollo service can throw regardless of domain:
 * `internal_error`, `validation_failed`, `not_found`, `conflict`,
 * `rate_limited`, `service_unavailable`, `timeout`, `unauthorized`,
 * `forbidden`.
 *
 * **Project-specific codes stay in the project**, not here. If a second,
 * unrelated service would never throw the exact same code, it doesn't belong
 * in commons. Define a service-local object that extends [ErrorCodes]:
 *
 * ```kotlin
 * // In apollo-deploy repo — NOT in apollo-commons
 * object DeployErrors : ErrorCodes("deploy") {
 *     val QuotaExceeded      = code("quota_exceeded")      // "deploy.quota_exceeded"
 *     val ProvisioningFailed = code("provisioning_failed") // "deploy.provisioning_failed"
 * }
 *
 * // In apollo-signal repo
 * object SignalErrors : ErrorCodes("signal") {
 *     val DeviceOffline = code("device_offline")           // "signal.device_offline"
 * }
 * ```
 *
 * The [prefix] enforces a namespace so codes from different services never
 * collide. Use the testkit [assertNoPrefixCollision] in your test suite to
 * catch drift as more services adopt the library.
 *
 * ## HTTP status mapping
 *
 * [ErrorCode.httpStatus] is set at declaration time via [ErrorCodes.code]. The
 * commons infrastructure-shaped codes have sensible defaults; project codes
 * can override via the `httpStatus` parameter.
 */
abstract class ErrorCodes(val prefix: String) {

    private val _all = mutableListOf<ErrorCode>()

    /** All codes declared in this namespace, in declaration order. */
    val all: List<ErrorCode> get() = _all.toList()

    /**
     * Declares a new [ErrorCode] within this namespace.
     *
     * @param suffix      Short snake_case suffix, e.g. `"quota_exceeded"`.
     * @param httpStatus  HTTP status integer (default: 500).
     * @param retryable   Whether clients should retry on this code.
     */
    protected fun code(
        suffix: String,
        httpStatus: Int = 500,
        retryable: Boolean = false,
    ): ErrorCode {
        require(suffix.isNotBlank()) { "ErrorCode suffix must not be blank" }
        require(!suffix.contains('.')) {
            "ErrorCode suffix '$suffix' must not contain dots — use underscores"
        }
        val ec = ErrorCode(
            value = "$prefix.$suffix",
            httpStatus = httpStatus,
            retryable = retryable,
        )
        _all.add(ec)
        return ec
    }
}

/**
 * An immutable, typed error code.
 *
 * Prefer comparing by identity (`===`) or value (`==`) rather than raw strings.
 */
data class ErrorCode(
    /** Fully-qualified dot-separated code, e.g. `"common.not_found"`. */
    val value: String,
    /** Default HTTP status for this code. */
    val httpStatus: Int,
    /** Whether clients should retry requests that fail with this code. */
    val retryable: Boolean = false,
) {
    override fun toString(): String = value
}

// ─── Built-in common codes ────────────────────────────────────────────────────

/**
 * Infrastructure-shaped error codes shared by every Apollo service.
 *
 * These describe failures that happen the same way regardless of domain:
 * a missing resource is missing whether it's a contact, a deployment, or a
 * sensor reading. Add a code here only when a second, unrelated service would
 * throw the exact same code.
 */
object CommonErrors : ErrorCodes("common") {

    /** Unexpected server-side failure with no more-specific classification. */
    val InternalError = code("internal_error", httpStatus = 500)

    /** Request input failed schema or business-rule validation. */
    val ValidationFailed = code("validation_failed", httpStatus = 422)

    /** The requested resource does not exist. */
    val NotFound = code("not_found", httpStatus = 404)

    /** The operation conflicts with current state (e.g. duplicate key). */
    val Conflict = code("conflict", httpStatus = 409)

    /** Caller is not authenticated. */
    val Unauthorized = code("unauthorized", httpStatus = 401)

    /** Caller is authenticated but lacks permission. */
    val Forbidden = code("forbidden", httpStatus = 403)

    /** Too many requests in a given time window. */
    val RateLimited = code("rate_limited", httpStatus = 429, retryable = true)

    /** A downstream dependency is unavailable. */
    val ServiceUnavailable = code("service_unavailable", httpStatus = 503, retryable = true)

    /** An operation exceeded its time budget. */
    val Timeout = code("timeout", httpStatus = 504, retryable = true)

    /** Request payload exceeds the allowed size. */
    val PayloadTooLarge = code("payload_too_large", httpStatus = 413)
}
