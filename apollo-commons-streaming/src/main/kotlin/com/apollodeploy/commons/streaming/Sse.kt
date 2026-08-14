package com.apollodeploy.commons.streaming

import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.sse.SSEServerContent
import io.ktor.sse.ServerSentEvent
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Sends [events] as a Server-Sent Events response.
 *
 * Set authentication, authorization, and any error response before calling
 * this function. The flow is collected for this connection only. When the
 * engine observes request cancellation, it cancels collection so subscriptions
 * can clean up normally; disconnect detection can be delayed by the engine or
 * an intermediary.
 *
 * Install Ktor's [io.ktor.server.sse.SSE] plugin before use. This helper owns
 * SSE framing, no-cache/proxy-buffering headers, and the comment heartbeat.
 */
suspend fun ApplicationCall.respondSse(
    events: Flow<ServerSentEvent>,
    heartbeatPeriod: Duration = 15.seconds,
) {
    require(heartbeatPeriod.isPositive()) { "heartbeatPeriod must be positive" }

    response.header("Cache-Control", "no-cache")
    response.header("X-Accel-Buffering", "no")
    respond(
        SSEServerContent(this) {
            val heartbeatJob =
                launch {
                    while (isActive) {
                        delay(heartbeatPeriod)
                        send(ServerSentEvent(comments = "heartbeat"))
                    }
                }

            try {
                events.collect(::send)
            } finally {
                heartbeatJob.cancelAndJoin()
            }
        },
    )
}

/**
 * Registers an SSE route backed by [events].
 *
 * The same flow is collected once for each connected client. Prefer the
 * request-aware overload when the stream depends on the authenticated request.
 */
fun Route.sseFlow(
    path: String,
    events: Flow<ServerSentEvent>,
    heartbeatPeriod: Duration = 15.seconds,
) {
    get(path) {
        call.respondSse(events, heartbeatPeriod)
    }
}

/**
 * Registers an SSE route that creates [events] for each connected client.
 *
 * Use this overload when event production depends on request data such as an
 * authorized resource, `Last-Event-ID`, or a request-scoped subscription.
 * Respond with authentication or validation errors before the flow is created
 * when the endpoint must return a non-SSE response.
 */
fun Route.sseFlow(
    path: String,
    heartbeatPeriod: Duration = 15.seconds,
    events: suspend ApplicationCall.() -> Flow<ServerSentEvent>,
) {
    get(path) {
        call.respondSse(call.events(), heartbeatPeriod)
    }
}
