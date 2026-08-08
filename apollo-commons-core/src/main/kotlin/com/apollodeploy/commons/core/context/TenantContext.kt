package com.apollodeploy.commons.core.context

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.coroutineContext

/**
 * Org-scoped [CoroutineContext] element that carries the active tenant identity
 * through the coroutine call graph without explicit parameter threading.
 *
 * ## Usage
 *
 * Install at the request boundary (e.g. a Ktor route handler):
 * ```kotlin
 * withContext(TenantContext(orgId = session.orgId, userId = session.userId)) {
 *     service.doWork()
 * }
 * ```
 *
 * Read anywhere downstream:
 * ```kotlin
 * val tenant = currentTenant()          // throws if not installed
 * val tenant = currentTenantOrNull()    // returns null if not installed
 * ```
 *
 * ## Why a CoroutineContext element?
 *
 * Passing `orgId` explicitly through every function is the safest approach but
 * creates noise in services with deep call stacks. A context element is
 * automatically propagated by `withContext`, `launch`, `async`, and
 * `supervisorScope`, so it doesn't leak across tenants the way a ThreadLocal
 * would, and it doesn't require every function signature to change.
 */
data class TenantContext(
    /** The active organization identifier. */
    val orgId: String,
    /** The acting user identifier; null for M2M/service calls. */
    val userId: String? = null,
    /** The acting user's role within [orgId]; null when not applicable. */
    val role: String? = null,
) : AbstractCoroutineContextElement(TenantContext) {

    companion object Key : CoroutineContext.Key<TenantContext>
}

/**
 * Returns the [TenantContext] from the current coroutine context, or null when
 * none has been installed.
 */
suspend fun currentTenantOrNull(): TenantContext? = coroutineContext[TenantContext]

/**
 * Returns the [TenantContext] from the current coroutine context.
 *
 * @throws IllegalStateException when no [TenantContext] has been installed.
 */
suspend fun currentTenant(): TenantContext =
    currentTenantOrNull()
        ?: error(
            "No TenantContext found in the current coroutine context. " +
                "Install one at the request boundary: " +
                "withContext(TenantContext(orgId = ..., userId = ...)) { ... }",
        )
