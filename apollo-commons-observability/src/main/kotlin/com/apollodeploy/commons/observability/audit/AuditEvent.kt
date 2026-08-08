package com.apollodeploy.commons.observability.audit

import kotlinx.serialization.Serializable
import java.time.Instant

/**
 * Immutable record of a security-relevant or compliance-significant action.
 *
 * Audit events are emitted fire-and-forget via [AuditEventEmitter]. They are
 * never thrown or awaited — a failure to emit must not fail the originating
 * request.
 *
 * @param action     Verb describing the action, e.g. `"contact.created"`.
 * @param actorId    User or service that performed the action.
 * @param orgId      Organization context; null for system actions.
 * @param resourceId The affected resource's external ID, if any.
 * @param metadata   Additional structured context (safe to log).
 * @param occurredAt Timestamp; defaults to [Instant.now] at construction.
 */
@Serializable
data class AuditEvent(
    val action: String,
    val actorId: String,
    val orgId: String? = null,
    val resourceId: String? = null,
    val metadata: Map<String, String> = emptyMap(),
    val occurredAt: String = Instant.now().toString(),
)

/**
 * Emits [AuditEvent]s to a backing store asynchronously.
 *
 * Implementations must never throw or block the caller — errors should be
 * logged internally and discarded.
 */
interface AuditEventEmitter {
    /**
     * Enqueues [event] for emission. Returns immediately.
     *
     * Implementations MUST NOT propagate exceptions — a failed emit must never
     * cause the originating request to fail.
     */
    fun emit(event: AuditEvent)
}

/** No-op emitter for tests and environments where auditing is disabled. */
object NoOpAuditEmitter : AuditEventEmitter {
    override fun emit(event: AuditEvent) { /* intentionally empty */ }
}
