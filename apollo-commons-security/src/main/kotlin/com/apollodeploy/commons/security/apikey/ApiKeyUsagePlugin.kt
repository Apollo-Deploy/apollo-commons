package com.apollodeploy.commons.security.apikey

import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.hooks.ResponseSent
import io.ktor.server.request.httpMethod
import io.ktor.util.AttributeKey
import kotlinx.coroutines.launch

/** Identity written by a verified API-key authentication provider. */
data class ApiKeyUsageIdentity(
    val keyId: String,
    val orgId: String,
)

/** A completed API-key request selected for usage reporting. */
data class ApiKeyUsageEvent(
    val keyId: String,
    val orgId: String,
    val method: String,
    val route: String,
    val statusCode: Int,
    val durationMs: Long?,
    val ip: String?,
)

/**
 * Delivers one API-key usage event. Implementations may perform network I/O.
 * The route plugin invokes this reporter asynchronously after the response is sent.
 */
fun interface ApiKeyUsageReporter {
    suspend fun report(event: ApiKeyUsageEvent)
}

/** Set by the API-key authentication provider after it verifies a key. */
val ApiKeyUsageIdentityKey: AttributeKey<ApiKeyUsageIdentity> =
    AttributeKey("apolloApiKeyUsageIdentity")

class ApiKeyUsagePluginConfig {
    lateinit var reporter: ApiKeyUsageReporter
    var route: String = ""
    var clientIp: (ApplicationCall) -> String? = { null }
}

/**
 * Reports authenticated API-key requests after their response is fully sent.
 * Install this only on the route or route group whose usage should be reported.
 */
val ApiKeyUsagePlugin =
    createRouteScopedPlugin(
        name = "ApiKeyUsage",
        createConfiguration = ::ApiKeyUsagePluginConfig,
    ) {
        val reporter = pluginConfig.reporter
        val route = pluginConfig.route
        require(route.isNotBlank()) { "ApiKeyUsagePlugin: route must not be blank" }
        val clientIp = pluginConfig.clientIp
        val startTimeKey = AttributeKey<Long>("apolloApiKeyUsageStartedAt")

        onCall { call ->
            call.attributes.put(startTimeKey, System.currentTimeMillis())
        }

        on(ResponseSent) { call ->
            val identity = call.attributes.getOrNull(ApiKeyUsageIdentityKey) ?: return@on
            val startTime = call.attributes.getOrNull(startTimeKey)
            val event =
                ApiKeyUsageEvent(
                    keyId = identity.keyId,
                    orgId = identity.orgId,
                    method = call.request.httpMethod.value,
                    route = route,
                    statusCode = call.response.status()?.value ?: 0,
                    durationMs = startTime?.let { System.currentTimeMillis() - it },
                    ip = clientIp(call),
                )

            call.application.launch {
                runCatching { reporter.report(event) }
                    .onFailure { error ->
                        call.application.environment.log.warn(
                            "API key usage reporting failed for keyId={} route={}",
                            event.keyId,
                            event.route,
                            error,
                        )
                    }
            }
        }
    }
