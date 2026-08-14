package com.apollodeploy.commons.observability.health

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("com.apollodeploy.commons.observability.health")

/**
 * Aggregates per-dependency health checks and exposes them on a `/health` route.
 *
 * A check returns [HealthStatus.UP] or [HealthStatus.DOWN] with an optional
 * detail string. The aggregated response is `200 OK` when all checks pass,
 * or `503 Service Unavailable` when any check fails.
 *
 * ## Usage
 * ```kotlin
 * fun Application.configureHealth(db: DatabasePool, redis: RedisPool) {
 *     installHealthRoute {
 *         check("database") {
 *             db.withConnection { conn -> conn.isValid(1) }
 *         }
 *         check("redis") {
 *             redis.ping()
 *         }
 *     }
 * }
 * ```
 *
 * Response shape:
 * ```json
 * {
 *   "status": "UP",
 *   "checks": {
 *     "database": { "status": "UP" },
 *     "redis":    { "status": "DOWN", "detail": "Connection refused" }
 *   }
 * }
 * ```
 */
fun Application.installHealthRoute(
    path: String = "/health",
    block: HealthCheckRegistry.() -> Unit,
) {
    val registry = HealthCheckRegistry().also(block)

    routing {
        get(path) {
            val results = registry.runAll()
            val overall =
                if (results.values.all { it.status == HealthStatus.UP }) {
                    HealthStatus.UP
                } else {
                    HealthStatus.DOWN
                }
            val status = if (overall == HealthStatus.UP) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable
            call.respond(
                status,
                HealthResponse(
                    status = overall.name,
                    checks =
                        results.mapValues { (_, v) ->
                            CheckResult(status = v.status.name, detail = v.detail)
                        },
                ),
            )
        }
    }
}

enum class HealthStatus { UP, DOWN }

data class CheckOutcome(
    val status: HealthStatus,
    val detail: String? = null,
)

class HealthCheckRegistry {
    private val checks = mutableMapOf<String, suspend () -> CheckOutcome>()

    /**
     * Registers a named check. Return `true` for UP, `false` for DOWN.
     */
    fun check(
        name: String,
        block: suspend () -> Boolean,
    ) {
        checks[name] = {
            try {
                if (block()) {
                    CheckOutcome(HealthStatus.UP)
                } else {
                    CheckOutcome(HealthStatus.DOWN, "check returned false")
                }
            } catch (ex: Throwable) {
                logger.warn("[health:{}] check failed: {}", name, ex.message)
                CheckOutcome(HealthStatus.DOWN, ex.message)
            }
        }
    }

    /**
     * Registers a named check that returns a [CheckOutcome] directly.
     */
    fun checkOutcome(
        name: String,
        block: suspend () -> CheckOutcome,
    ) {
        checks[name] = {
            try {
                block()
            } catch (ex: Throwable) {
                logger.warn("[health:{}] check failed: {}", name, ex.message)
                CheckOutcome(HealthStatus.DOWN, ex.message)
            }
        }
    }

    internal suspend fun runAll(): Map<String, CheckOutcome> = checks.entries.associate { (name, fn) -> name to fn() }
}

@Serializable
private data class HealthResponse(
    val status: String,
    val checks: Map<String, CheckResult>,
)

@Serializable
private data class CheckResult(
    val status: String,
    val detail: String? = null,
)
