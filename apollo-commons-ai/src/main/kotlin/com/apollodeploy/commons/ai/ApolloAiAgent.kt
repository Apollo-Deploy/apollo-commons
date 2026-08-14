package com.apollodeploy.commons.ai

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.GraphAIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.prompt.Prompt
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.executor.model.executeStructured
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.params.LLMParams
import ai.koog.prompt.streaming.StreamFrame
import ai.koog.prompt.streaming.filterTextOnly
import ai.koog.prompt.streaming.requireEndFrame
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.KSerializer
import org.slf4j.LoggerFactory
import kotlin.time.Duration

/**
 * A configured agent, built by [aiAgent].
 *
 * Every call constructs a fresh Koog [AIAgent], so a single instance is safe to
 * share across concurrent requests.
 */
class ApolloAiAgent internal constructor(
    val name: String,
    val skills: List<String>,
    private val executor: PromptExecutor,
    private val model: LLModel,
    private val systemPrompt: String,
    private val temperature: Double?,
    private val maxIterations: Int,
    private val timeout: Duration?,
    private val toolRegistry: ToolRegistry,
    private val installFeatures: GraphAIAgent.FeatureContext.() -> Unit,
) {
    private val logger = LoggerFactory.getLogger("com.apollodeploy.commons.ai.$name")

    /** Runs the agent, letting it call tools until it produces a final answer. */
    suspend fun run(input: String): String {
        logger.debug("[ai:{}] run with {} tool(s)", name, toolRegistry.tools.size)
        val agent =
            AIAgent(
                promptExecutor = executor,
                llmModel = model,
                systemPrompt = systemPrompt,
                temperature = temperature,
                maxIterations = maxIterations,
                toolRegistry = toolRegistry,
                installFeatures = installFeatures,
            )
        return withBudget { agent.run(input) }
    }

    /**
     * Streams the answer as text deltas, for token-by-token UIs.
     *
     * ```kotlin
     * agent.stream("Draft a welcome email").collect { delta -> emit(delta) }
     * ```
     */
    fun stream(input: String): Flow<String> = streamFrames(input).filterTextOnly()

    /**
     * Streams raw [StreamFrame]s — text and reasoning deltas, tool-call frames,
     * and the terminating `End` frame. Use this when the caller needs more than
     * plain text.
     *
     * Streaming is a single LLM pass: frames may report tool calls, but nothing
     * executes them. Use [run] when the agent needs its tool loop.
     *
     * The flow fails with `IncompleteStreamException` if the connection drops
     * before the `End` frame, rather than completing silently. [timeout] does
     * not apply — cancel the collecting coroutine instead.
     */
    fun streamFrames(input: String): Flow<StreamFrame> =
        executor.executeStreaming(prompt = promptFor(input), model = model).requireEndFrame()

    /**
     * Requests a single `@Serializable` result.
     *
     * Tools are unavailable during structured calls — Koog constrains the model
     * to the schema instead.
     */
    suspend fun <T> structured(
        serializer: KSerializer<T>,
        input: String,
        examples: List<T> = emptyList(),
    ): T {
        logger.debug("[ai:{}] structured run for {}", name, serializer.descriptor.serialName)
        val result =
            withBudget {
                executor.executeStructured(
                    prompt = promptFor(input),
                    model = model,
                    serializer = serializer,
                    examples = examples,
                )
            }
        return result
            .getOrElse { cause ->
                throw AiException(
                    AiErrors.InvalidResponse,
                    "AI agent '$name' returned an unusable structured response",
                    cause,
                )
            }.data
    }

    private fun promptFor(input: String): Prompt {
        val params = temperature?.let { LLMParams(temperature = it) } ?: LLMParams()
        return prompt(name, params = params) {
            if (systemPrompt.isNotEmpty()) system(systemPrompt)
            user(input)
        }
    }

    private suspend fun <T> withBudget(block: suspend () -> T): T =
        if (timeout == null) {
            block()
        } else {
            try {
                withTimeout(timeout) { block() }
            } catch (ex: TimeoutCancellationException) {
                throw AiException(AiErrors.Timeout, "AI agent '$name' timed out after $timeout", ex)
            }
        }
}
