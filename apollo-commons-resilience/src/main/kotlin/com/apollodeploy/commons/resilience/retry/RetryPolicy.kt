package com.apollodeploy.commons.resilience.retry

import com.apollodeploy.commons.core.error.DomainException
import kotlinx.coroutines.delay
import org.slf4j.LoggerFactory
import kotlin.math.min

private val logger = LoggerFactory.getLogger("com.apollodeploy.commons.resilience.retry")

/**
 * Configures retry behaviour for a block of suspending code.
 *
 * @param maxAttempts      Total attempts, including the first (default 3).
 * @param initialDelayMs   Delay after the first failure (default 100 ms).
 * @param maxDelayMs       Cap on exponential growth (default 5_000 ms).
 * @param multiplier       Backoff multiplier (default 2.0 → exponential).
 * @param jitterFactor     Fraction of delay added as random jitter (0.0–1.0).
 * @param retryOn          Predicate selecting which exceptions warrant a retry.
 *   Default: retries [DomainException] when [DomainException.retryable] is true,
 *   and all non-[DomainException] exceptions.
 */
data class RetryPolicy(
    val maxAttempts: Int = 3,
    val initialDelayMs: Long = 100L,
    val maxDelayMs: Long = 5_000L,
    val multiplier: Double = 2.0,
    val jitterFactor: Double = 0.1,
    val retryOn: (Throwable) -> Boolean = { ex ->
        when (ex) {
            is DomainException -> ex.retryable
            else -> true
        }
    },
) {
    init {
        require(maxAttempts >= 1) { "maxAttempts must be >= 1" }
        require(initialDelayMs >= 0) { "initialDelayMs must be >= 0" }
        require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
        require(multiplier >= 1.0) { "multiplier must be >= 1.0" }
        require(jitterFactor in 0.0..1.0) { "jitterFactor must be in 0.0..1.0" }
    }

    companion object {
        /** Pre-built policy for fast, low-stakes idempotent operations. */
        val Fast = RetryPolicy(maxAttempts = 3, initialDelayMs = 50L, maxDelayMs = 500L)

        /** Pre-built policy for slower upstream calls (e.g. external HTTP). */
        val External = RetryPolicy(maxAttempts = 3, initialDelayMs = 500L, maxDelayMs = 10_000L, multiplier = 2.0, jitterFactor = 0.2)

        /** No retry — execute exactly once. */
        val None = RetryPolicy(maxAttempts = 1)
    }
}

/**
 * Executes [block] with retry according to [policy].
 *
 * On the final attempt, the last exception is re-thrown as-is.
 *
 * ```kotlin
 * val result = withRetry(RetryPolicy.External) {
 *     httpClient.post(url, body)
 * }
 * ```
 */
suspend fun <T> withRetry(
    policy: RetryPolicy = RetryPolicy(),
    operationName: String = "operation",
    block: suspend () -> T,
): T {
    var lastException: Throwable? = null
    var delayMs = policy.initialDelayMs

    for (attempt in 1..policy.maxAttempts) {
        try {
            return block()
        } catch (ex: Throwable) {
            lastException = ex
            if (attempt == policy.maxAttempts || !policy.retryOn(ex)) {
                throw ex
            }
            val jitter = (delayMs * policy.jitterFactor * Math.random()).toLong()
            val actualDelay = min(delayMs + jitter, policy.maxDelayMs)
            logger.warn(
                "[retry] {} failed on attempt {}/{}, retrying in {}ms — {}",
                operationName,
                attempt,
                policy.maxAttempts,
                actualDelay,
                ex.message,
            )
            delay(actualDelay)
            delayMs = min((delayMs * policy.multiplier).toLong(), policy.maxDelayMs)
        }
    }
    throw lastException!!
}
