package com.apollodeploy.commons.ai

import ai.koog.agents.core.tools.ToolBase

/**
 * A reusable capability: a block of system instructions plus the tools that
 * back it.
 *
 * Skills are the composition unit of this module — an agent is a base prompt
 * plus the skills it was given. Implement it for capabilities shared across
 * services:
 *
 * ```kotlin
 * object HtmlEmailSkill : AiSkill {
 *     override val name = "html-email"
 *     override val instructions = "Produce inline-styled, table-based HTML email."
 * }
 * ```
 */
interface AiSkill {
    /** Short identifier, used as the prompt section heading and in logs. */
    val name: String

    /** Instructions appended to the agent's system prompt. */
    val instructions: String

    /** Tools this skill needs. Empty for prompt-only skills. */
    val tools: List<ToolBase<*, *>>
        get() = emptyList()
}

/**
 * Declares the skills of an agent.
 *
 * ```kotlin
 * skills {
 *     +HtmlEmailSkill                  // a shared skill object
 *     skill("brand-voice") {           // or an inline one
 *         instructions = "Warm, concise, never salesy."
 *         tools(BrandTools(brandRepo))
 *     }
 * }
 * ```
 */
@AiDsl
class AiSkillsSpec internal constructor() {
    private val skills = mutableListOf<AiSkill>()

    /** Adds an existing skill. */
    operator fun AiSkill.unaryPlus() {
        skills += this
    }

    /** Adds an existing skill. */
    fun skill(skill: AiSkill) {
        skills += skill
    }

    /** Declares a skill inline. */
    fun skill(
        name: String,
        configure: AiSkillSpec.() -> Unit,
    ) {
        skills += AiSkillSpec(name).apply(configure).build()
    }

    internal fun build(): List<AiSkill> = skills.toList()
}

/** Builder for an inline skill: instructions plus the tool block of [AiToolsSpec]. */
@AiDsl
class AiSkillSpec internal constructor(
    private val name: String,
) : AiToolsSpec() {
    /** Instructions appended to the agent's system prompt. */
    var instructions: String = ""

    internal fun build(): AiSkill {
        require(name.isNotBlank()) { "Skill name must not be blank" }
        require(instructions.isNotBlank()) { "Skill '$name' must have instructions" }
        return SimpleAiSkill(name, instructions.trim(), collectTools())
    }
}

private class SimpleAiSkill(
    override val name: String,
    override val instructions: String,
    override val tools: List<ToolBase<*, *>>,
) : AiSkill
