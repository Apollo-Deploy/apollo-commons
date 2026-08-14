package com.apollodeploy.commons.ai

import ai.koog.a2a.client.A2AClient
import ai.koog.agents.a2a.client.feature.A2AAgentClient
import ai.koog.agents.core.agent.GraphAIAgent
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.longtermmemory.feature.LongTermMemory
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import kotlin.time.Duration

/**
 * Declares an agent.
 *
 * ```kotlin
 * val agent = aiAgent("signal-template") {
 *     llm {
 *         provider(AiProvider.OpenAI, System.getenv("OPENAI_API_KEY"))
 *         model = OpenAIModels.Chat.GPT4o
 *         temperature = 0.3
 *     }
 *     systemPrompt = "You write marketing email templates."
 *     timeout = 30.seconds
 *
 *     skills { +HtmlEmailSkill }
 *     tools { registry(mcpRegistry) }
 *     memory { retrieval { storage = vectorStorage } }
 *     a2a { remote("planner", "https://planner.internal/a2a") }
 * }
 * ```
 *
 * The block is pure configuration — nothing connects until the agent runs.
 */
fun aiAgent(
    name: String = "apollo-agent",
    configure: AiAgentSpec.() -> Unit,
): ApolloAiAgent = AiAgentSpec(name).apply(configure).build()

/** Top level of the agent DSL. */
@AiDsl
class AiAgentSpec internal constructor(
    private val name: String,
) {
    /** Base system prompt. Skill instructions are appended to it. */
    var systemPrompt: String = ""

    /** Wall-clock budget for [ApolloAiAgent.run] and structured calls. */
    var timeout: Duration? = null

    private val llm = AiLlmSpec()
    private val skills = AiSkillsSpec()
    private val tools = AiToolsSpec()
    private val a2a = AiA2aSpec()
    private var memory: (LongTermMemory.Config.() -> Unit)? = null
    private var features: GraphAIAgent.FeatureContext.() -> Unit = {}

    /** Model, executor, and sampling. Required. */
    fun llm(configure: AiLlmSpec.() -> Unit) = llm.configure()

    /** Capabilities: instructions plus their tools. */
    fun skills(configure: AiSkillsSpec.() -> Unit) = skills.configure()

    /** Tools that do not belong to a single skill. */
    fun tools(configure: AiToolsSpec.() -> Unit) = tools.configure()

    /**
     * Long-term memory (RAG). Retrieval augments the prompt before each call;
     * ingestion persists the conversation when the run completes. Takes Koog's
     * own config block:
     *
     * ```kotlin
     * memory {
     *     retrieval { storage = vectorStorage; searchStrategy = SimilaritySearchStrategy(topK = 5) }
     *     ingestion { storage = vectorStorage }
     * }
     * ```
     */
    fun memory(configure: LongTermMemory.Config.() -> Unit) {
        memory = configure
    }

    /** Remote A2A agents this agent can delegate to. */
    fun a2a(configure: AiA2aSpec.() -> Unit) = a2a.configure()

    /** Escape hatch for any other Koog feature, e.g. OpenTelemetry. */
    fun features(install: GraphAIAgent.FeatureContext.() -> Unit) {
        features = install
    }

    internal fun build(): ApolloAiAgent {
        val resolved = llm.resolve(name)
        val declaredSkills = skills.build()

        return ApolloAiAgent(
            name = name,
            skills = declaredSkills.map { it.name },
            executor = resolved.executor,
            model = resolved.model,
            systemPrompt = composePrompt(systemPrompt, declaredSkills),
            temperature = llm.temperature,
            maxIterations = llm.maxIterations,
            timeout = timeout,
            toolRegistry = ToolRegistry { tools(declaredSkills.flatMap { it.tools } + tools.collectTools()) },
            installFeatures = featureInstaller(memory, a2a.build(), features),
        )
    }
}

/** Model and executor configuration. */
@AiDsl
class AiLlmSpec internal constructor() {
    /** Koog executor performing the calls. Set it directly or via [provider]. */
    var executor: PromptExecutor? = null

    /** Model to call, e.g. `OpenAIModels.Chat.GPT4o`. */
    var model: LLModel? = null

    /** Sampling temperature. Provider default when null. */
    var temperature: Double? = null

    /** Cap on tool-calling iterations within a single run. */
    var maxIterations: Int = 50

    /** Uses the built-in executor for [provider]. */
    fun provider(
        provider: AiProvider,
        apiKey: String,
    ) {
        executor = promptExecutorFor(provider, apiKey)
    }

    internal fun resolve(agentName: String): Resolved {
        val executor =
            executor
                ?: throw AiException(AiErrors.NotConfigured, "AI agent '$agentName' has no llm executor")
        val model =
            model
                ?: throw AiException(AiErrors.NotConfigured, "AI agent '$agentName' has no llm model")
        return Resolved(executor, model)
    }

    internal data class Resolved(
        val executor: PromptExecutor,
        val model: LLModel,
    )
}

private fun composePrompt(
    base: String,
    skills: List<AiSkill>,
): String =
    (listOf(base.trim()) + skills.map { "## ${it.name}\n${it.instructions}" })
        .filter { it.isNotEmpty() }
        .joinToString("\n\n")

private fun featureInstaller(
    memory: (LongTermMemory.Config.() -> Unit)?,
    a2aClients: Map<String, A2AClient>,
    extra: GraphAIAgent.FeatureContext.() -> Unit,
): GraphAIAgent.FeatureContext.() -> Unit =
    {
        memory?.let { install(LongTermMemory, it) }
        if (a2aClients.isNotEmpty()) {
            install(A2AAgentClient) { this.a2aClients = a2aClients }
        }
        extra()
    }
