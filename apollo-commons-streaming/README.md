# apollo-commons-streaming

A small Ktor adapter for exposing a `Flow<ServerSentEvent>` as a Server-Sent Events route.

## Usage

Install Ktor's SSE plugin. Use the request-aware route overload for API endpoints so every browser connection gets its own authorized stream:

```kotlin
import com.apollodeploy.commons.streaming.sseFlow
import io.ktor.server.application.install
import io.ktor.server.routing.routing
import io.ktor.server.sse.SSE

install(SSE)
routing {
    sseFlow("/events") {
        val account = requireAuthenticatedAccount()
        events.forAccount(account.id)
    }
}
```

For an existing controller handler, authenticate and validate first, then respond directly:

```kotlin
suspend fun stream(call: ApplicationCall) {
    val account = requireAuthenticatedAccount(call) ?: return
    call.respondSse(events.forAccount(account.id))
}
```

The adapter configures a comment heartbeat every 15 seconds by default and
collects the flow once per client. Ktor cancels collection after it observes a
disconnected client; that detection can be delayed by the server engine or a
proxy. Pass a different `heartbeatPeriod` when a service needs another interval.

## Scope

This module owns only HTTP SSE transport. The consuming service owns:

- authentication and authorization;
- event production, fan-out, and subscription cleanup;
- event IDs, replay, deduplication, and terminal events; and
- payload serialization.

Use Ktor's `ServerSentEvent` directly so consumers can choose their event,
data, ID, and retry fields without another commons model.
