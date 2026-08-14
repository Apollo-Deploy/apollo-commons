package com.apollodeploy.commons.ai

import ai.koog.a2a.client.A2AClient
import ai.koog.a2a.client.UrlAgentCardResolver
import ai.koog.a2a.transport.client.jsonrpc.http.HttpJSONRPCClientTransport
import io.ktor.client.HttpClient

/**
 * Registers the remote A2A agents this agent may delegate to.
 *
 * ```kotlin
 * a2a {
 *     remote("planner", "https://planner.internal/a2a")
 *     client("legacy", existingA2AClient)
 * }
 * ```
 *
 * Strategy nodes reach the clients through Koog's `withA2AAgentClient { }`.
 */
@AiDsl
class AiA2aSpec internal constructor() {
    private val clients = mutableMapOf<String, A2AClient>()

    /** Registers a remote agent served over JSON-RPC HTTP at [url]. */
    fun remote(
        id: String,
        url: String,
        httpClient: HttpClient? = null,
    ) {
        require(id.isNotBlank()) { "A2A agent id must not be blank" }
        val http = httpClient ?: HttpClient()
        client(
            id,
            A2AClient(
                transport = HttpJSONRPCClientTransport(url = url, baseHttpClient = http),
                agentCardResolver = UrlAgentCardResolver(baseUrl = url, baseHttpClient = http),
            ),
        )
    }

    /** Registers an already-built client, for custom transports or auth. */
    fun client(
        id: String,
        client: A2AClient,
    ) {
        require(clients.put(id, client) == null) { "A2A agent '$id' is already registered" }
    }

    internal fun build(): Map<String, A2AClient> = clients.toMap()
}
