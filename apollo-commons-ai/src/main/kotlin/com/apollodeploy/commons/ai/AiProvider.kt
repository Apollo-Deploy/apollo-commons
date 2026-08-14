package com.apollodeploy.commons.ai

import ai.koog.prompt.executor.clients.anthropic.AnthropicLLMClient
import ai.koog.prompt.executor.clients.deepseek.DeepSeekLLMClient
import ai.koog.prompt.executor.clients.google.GoogleLLMClient
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openrouter.OpenRouterLLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.model.PromptExecutor

/**
 * LLM providers with a ready-made executor built from an API key.
 *
 * Pick models from the matching Koog catalogue: [OpenAI] → `OpenAIModels`,
 * [Anthropic] → `AnthropicModels`, [Google] → `GoogleModels`,
 * [DeepSeek] → `DeepSeekModels`, [OpenRouter] → `OpenRouterModels`.
 */
enum class AiProvider { OpenAI, Anthropic, Google, DeepSeek, OpenRouter }

/**
 * Builds the Koog [PromptExecutor] for [provider].
 *
 * For anything else — Ollama, Bedrock, Azure, a custom base URL, or a shared
 * HTTP client — build the executor yourself and assign
 * [AiLlmSpec.executor] directly.
 */
fun promptExecutorFor(
    provider: AiProvider,
    apiKey: String,
): PromptExecutor {
    require(apiKey.isNotBlank()) { "apiKey must not be blank" }
    val client =
        when (provider) {
            AiProvider.OpenAI -> OpenAILLMClient(apiKey)
            AiProvider.Anthropic -> AnthropicLLMClient(apiKey)
            AiProvider.Google -> GoogleLLMClient(apiKey)
            AiProvider.DeepSeek -> DeepSeekLLMClient(apiKey)
            AiProvider.OpenRouter -> OpenRouterLLMClient(apiKey)
        }
    return MultiLLMPromptExecutor(client)
}
