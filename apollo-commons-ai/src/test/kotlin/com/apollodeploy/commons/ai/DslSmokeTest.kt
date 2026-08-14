package com.apollodeploy.commons.ai

import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.inspectors.forAll
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

private class BrandTools : ToolSet {
    @Tool
    fun brandColor(): String = "#0A84FF"
}

private object HtmlEmailSkill : AiSkill {
    override val name = "html-email"
    override val instructions = "Produce inline-styled, table-based HTML email."
}

class DslSmokeTest :
    StringSpec({
        "builds an agent from the full dsl" {
            val agent =
                aiAgent("signal-template") {
                    llm {
                        provider(AiProvider.OpenAI, "test-key")
                        model = OpenAIModels.Chat.GPT4o
                        temperature = 0.3
                        maxIterations = 12
                    }
                    systemPrompt = "You write marketing email templates."
                    timeout = 30.seconds

                    skills {
                        +HtmlEmailSkill
                        skill("brand-voice") {
                            instructions = "Warm, concise, never salesy."
                            tools(BrandTools())
                        }
                    }
                    tools {
                        exitTool()
                    }
                    memory {
                        // left unconfigured: feature installs, neither retrieval nor ingestion active
                    }
                    a2a {
                        remote("planner", "http://localhost:9999/a2a")
                    }
                }

            agent.name shouldBe "signal-template"
            agent.skills shouldContainExactly listOf("html-email", "brand-voice")
        }

        "builds an executor for every api-key provider" {
            AiProvider.entries.forAll { provider ->
                promptExecutorFor(provider, "test-key").shouldNotBeNull()
            }
        }

        "fails fast when the model is missing" {
            val error =
                shouldThrow<AiException> {
                    aiAgent("broken") {
                        llm { provider(AiProvider.Anthropic, "test-key") }
                    }
                }
            error.code shouldBe AiErrors.NotConfigured
        }
    })
