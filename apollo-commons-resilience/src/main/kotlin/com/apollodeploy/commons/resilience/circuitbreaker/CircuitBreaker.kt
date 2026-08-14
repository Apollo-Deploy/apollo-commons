package com.apollodeploy.commons.resilience.circuitbreaker

import com.apollodeploy.commons.core.error.CommonErrors
import com.apollodeploy.commons.core.error.DomainException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.slf4j.LoggerFactory
import java.time.Instant

/**
 * Coroutine-safe circuit breaker.
 *
 * Transitions:
 * ```
 * CLOSED ──(failures >= threshold)──► OPEN
 * OPEN   ──(resetTimeout elapsed)───► HALF_OPEN
 * HALF_OPEN ──(success)────────────► CLOSED
 * HALF_OPEN ──(failure)────────────► OPEN
 * ```
 *
 * When OPEN, calls fail immediately with [CircuitBreakerOpenException] rather
 * than waiting for the upstream to respond.
 *
 * ## Usage
 * ```kotlin
 * val breaker = CircuitBreaker("payment-service", failureThreshold = 5)
 *
 * val result = breaker.call {
 *     paymentClient.charge(amount)
 * }
 * ```
 *
 * @param name              Human-readable name for logging.
 * @param failureThreshold  Consecutive failures before opening (default 5).
 * @param resetTimeoutMs    Milliseconds before attempting half-open (default 30 s).
 * @param successThreshold  Successes in HALF_OPEN before closing (default 1).
 */
class CircuitBreaker(
    val name: String,
    private val failureThreshold: Int = 5,
    private val resetTimeoutMs: Long = 30_000L,
    private val successThreshold: Int = 1,
) {
    private val mutex = Mutex()
    private val logger = LoggerFactory.getLogger("com.apollodeploy.commons.resilience.circuitbreaker.$name")

    @Volatile private var state: State = State.Closed

    @Volatile private var failureCount: Int = 0

    @Volatile private var successCount: Int = 0

    @Volatile private var lastFailureAt: Instant? = null

    enum class State { Closed, Open, HalfOpen }

    /** Current state — read-only for monitoring. */
    fun state(): State = state

    /**
     * Executes [block] through the circuit breaker.
     *
     * @throws CircuitBreakerOpenException immediately when the circuit is OPEN.
     * @throws the original exception on failure, and records it.
     */
    suspend fun <T> call(block: suspend () -> T): T {
        checkOpen()
        return try {
            val result = block()
            recordSuccess()
            result
        } catch (ex: Throwable) {
            recordFailure()
            throw ex
        }
    }

    private suspend fun checkOpen() {
        mutex.withLock {
            when (state) {
                State.Open -> {
                    val elapsed =
                        lastFailureAt?.let {
                            java.time.Duration
                                .between(it, Instant.now())
                                .toMillis()
                        } ?: Long.MAX_VALUE
                    if (elapsed >= resetTimeoutMs) {
                        logger.info("[circuit-breaker:{}] OPEN → HALF_OPEN", name)
                        state = State.HalfOpen
                        successCount = 0
                    } else {
                        throw CircuitBreakerOpenException(
                            message = "Circuit breaker '$name' is OPEN — upstream unavailable",
                        )
                    }
                }
                else -> {}
            }
        }
    }

    private suspend fun recordSuccess() {
        mutex.withLock {
            when (state) {
                State.HalfOpen -> {
                    successCount++
                    if (successCount >= successThreshold) {
                        logger.info("[circuit-breaker:{}] HALF_OPEN → CLOSED after {} successes", name, successCount)
                        state = State.Closed
                        failureCount = 0
                        successCount = 0
                    }
                }
                State.Closed -> failureCount = 0
                else -> {}
            }
        }
    }

    private suspend fun recordFailure() {
        mutex.withLock {
            lastFailureAt = Instant.now()
            failureCount++
            if (state == State.Closed && failureCount >= failureThreshold) {
                logger.warn("[circuit-breaker:{}] CLOSED → OPEN after {} failures", name, failureCount)
                state = State.Open
            } else if (state == State.HalfOpen) {
                logger.warn("[circuit-breaker:{}] HALF_OPEN → OPEN (probe failed)", name)
                state = State.Open
                failureCount = failureThreshold
            }
        }
    }
}

class CircuitBreakerOpenException(
    message: String,
) : DomainException(
        code = CommonErrors.ServiceUnavailable,
        message = message,
    )
