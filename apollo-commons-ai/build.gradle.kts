/**
 * apollo-commons-ai
 *
 * Koog-backed AI agents behind a Kotlin DSL: provider selection, composable
 * skills, tools (built-in, annotation-based, MCP), long-term memory, A2A, and
 * streaming — with failures mapped onto Apollo domain errors.
 *
 * Koog splits its releases into a stable stream and a beta stream. The agent
 * core is stable; tools/MCP/memory/A2A still ship as beta, hence two versions.
 */
plugins {
    kotlin("plugin.serialization")
}

val koogVersion = "1.1.1"
val koogBetaVersion = "1.1.1-beta"

dependencies {
    api(project(":apollo-commons-core"))
    api("ai.koog:koog-agents:$koogVersion")
    api("ai.koog:prompt-executor-openrouter-client:$koogVersion")
    api("ai.koog:prompt-executor-google-client:$koogBetaVersion")
    api("ai.koog:prompt-executor-deepseek-client:$koogBetaVersion")
    api("ai.koog:agents-ext:$koogBetaVersion")
    api("ai.koog:agents-mcp:$koogBetaVersion")
    api("ai.koog:agents-features-longterm-memory:$koogBetaVersion")
    api("ai.koog:agents-features-a2a-client:$koogBetaVersion")
    api("ai.koog:a2a-client:$koogBetaVersion")
    api("ai.koog:a2a-transport-client-jsonrpc-http:$koogBetaVersion")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("org.slf4j:slf4j-api:2.0.17")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("io.mockk:mockk:1.13.13")
}
