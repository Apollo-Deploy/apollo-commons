/**
 * apollo-commons-streaming
 *
 * Small Ktor Server-Sent Events (SSE) adapter for collecting a Flow per client.
 * Event production, authorization, replay, and fan-out remain service-owned.
 */
dependencies {
    api("io.ktor:ktor-server-sse:3.4.2")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
}
