package com.apollodeploy.commons.core.context

import io.ktor.http.HttpHeaders
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.callid.CallId
import java.util.UUID

private const val MAX_REQUEST_ID_LENGTH = 128

fun Application.installRequestIds() {
    install(CallId) {
        header(HttpHeaders.XRequestId)

        verify { requestId ->
            requestId.length in 1..MAX_REQUEST_ID_LENGTH &&
                requestId.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }
        }

        generate {
            "req-${UUID.randomUUID()}"
        }
    }
}
