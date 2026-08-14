package com.apollodeploy.commons.ai

import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.mcp.McpToolRegistryProvider
import ai.koog.agents.mcp.fromProcess
import io.ktor.client.HttpClient

/**
 * Tool registries backed by Model Context Protocol servers.
 *
 * Connecting talks to the server, so these are suspending and live outside the
 * agent DSL. Build the registry once at startup, then hand it to the agent:
 *
 * ```kotlin
 * val filesystem = AiMcp.streamableHttp("http://localhost:3000/mcp")
 *
 * val agent = aiAgent("repo-assistant") {
 *     llm { provider(AiProvider.OpenAI, apiKey); model = OpenAIModels.Chat.GPT4o }
 *     tools { registry(filesystem) }
 * }
 * ```
 */
object AiMcp {
    /**
     * Connects over Streamable HTTP — the recommended transport for remote
     * servers.
     *
     * Pass [httpClient] to reuse a client across servers; you then own its
     * lifecycle. Otherwise Koog creates one and closes it with the transport.
     */
    suspend fun streamableHttp(
        url: String,
        httpClient: HttpClient? = null,
    ): ToolRegistry =
        McpToolRegistryProvider.streamableHttp {
            this.url = url
            this.httpClient = httpClient
        }

    /** Connects over server-sent events. */
    suspend fun sse(url: String): ToolRegistry = McpToolRegistryProvider.fromSseUrl(url)

    /** Connects over stdio to an already-started server process. */
    suspend fun process(process: Process): ToolRegistry = McpToolRegistryProvider.fromProcess(process)
}
