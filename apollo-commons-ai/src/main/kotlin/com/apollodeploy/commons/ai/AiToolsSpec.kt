package com.apollodeploy.commons.ai

import ai.koog.agents.core.tools.ToolBase
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.ToolSet
import ai.koog.agents.core.tools.reflect.asTools
import ai.koog.agents.ext.tool.AskUser
import ai.koog.agents.ext.tool.ExitTool
import ai.koog.agents.ext.tool.SayToUser

/**
 * Collects the tools an agent (or a single skill) can call.
 *
 * ```kotlin
 * tools {
 *     tool(myTool)                 // a single Koog tool
 *     tools(BrandTools(brandRepo)) // every @Tool method of a ToolSet
 *     registry(mcpRegistry)        // everything from an MCP server
 *     exitTool()                   // Koog built-in
 * }
 * ```
 */
@AiDsl
open class AiToolsSpec internal constructor() {
    private val tools = mutableListOf<ToolBase<*, *>>()

    /** Adds a single Koog tool. */
    fun tool(tool: ToolBase<*, *>) {
        tools += tool
    }

    /** Adds Koog tools. */
    fun tools(vararg tools: ToolBase<*, *>) {
        this.tools += tools
    }

    /** Adds every `@Tool` annotated method of [toolSet]. */
    fun tools(toolSet: ToolSet) {
        tools += toolSet.asTools()
    }

    /** Adds every tool of [registry] — the way MCP tool sets are attached. */
    fun registry(registry: ToolRegistry) {
        tools += registry.tools
    }

    /** Built-in: lets the agent print a message (stdout). */
    fun sayToUser() = tool(SayToUser)

    /** Built-in: lets the agent ask the operator a question (stdin/stdout). */
    fun askUser() = tool(AskUser)

    /** Built-in: lets the agent end the conversation deliberately. */
    fun exitTool() = tool(ExitTool)

    /**
     * The console built-ins as one group. Suited to CLIs and local tooling —
     * they read and write the process streams, so avoid them in request
     * handlers.
     */
    fun consoleTools() {
        sayToUser()
        askUser()
        exitTool()
    }

    internal fun collectTools(): List<ToolBase<*, *>> = tools.toList()
}
