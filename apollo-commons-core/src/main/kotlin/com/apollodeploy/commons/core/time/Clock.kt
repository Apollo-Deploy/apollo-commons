package com.apollodeploy.commons.core.time

import java.time.Instant

/**
 * Mockable clock port — eliminates direct [Instant.now] / [System.currentTimeMillis]
 * calls so all time-dependent code is deterministic in tests.
 *
 * ```kotlin
 * class MyService(private val clock: Clock = SystemClock) {
 *     fun isExpired(expiresAt: Instant) = clock.now().isAfter(expiresAt)
 * }
 *
 * // In tests:
 * val svc = MyService(clock = FixedClock(Instant.parse("2024-01-15T12:00:00Z")))
 * ```
 */
interface Clock {
    fun now(): Instant

    fun nowEpochSeconds(): Long = now().epochSecond

    fun nowEpochMillis(): Long = now().toEpochMilli()
}

/** Production implementation — delegates to the JVM UTC system clock. */
object SystemClock : Clock {
    override fun now(): Instant = Instant.now()
}

/**
 * Test-friendly fixed-time clock. Returns the same [instant] on every call.
 * Thread-safe; [instant] is a constructor val.
 */
class FixedClock(
    val instant: Instant,
) : Clock {
    constructor(isoString: String) : this(Instant.parse(isoString))

    override fun now(): Instant = instant
}

/**
 * Mutable test clock — allows advancing time step by step in unit tests.
 *
 * ```kotlin
 * val clock = MutableClock(Instant.parse("2024-01-01T00:00:00Z"))
 * clock.advance(java.time.Duration.ofMinutes(5))
 * ```
 */
class MutableClock(
    initial: Instant,
) : Clock {
    @Volatile var current: Instant = initial
        private set

    override fun now(): Instant = current

    fun advance(duration: java.time.Duration) {
        current = current.plus(duration)
    }

    fun set(instant: Instant) {
        current = instant
    }
}
