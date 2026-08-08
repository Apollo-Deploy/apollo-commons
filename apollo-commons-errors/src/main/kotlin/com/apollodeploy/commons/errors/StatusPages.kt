package com.apollodeploy.commons.errors

import com.apollodeploy.commons.core.error.DomainException
import com.apollodeploy.commons.core.error.ErrorEnvelope
import com.apollodeploy.commons.core.error.ErrorResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond

/**
 * Installs a [StatusPages] handler that translates [DomainException] subtypes
 * and unhandled [Throwable]s into [ErrorResponse] JSON.
 *
 * Response shape:
 * ```json
 * { "error": { "code": "common.not_found", "message": "...", "retryable": false } }
 * ```
 *
 * ## Install
 * ```kotlin
 * fun Application.configureErrors() {
 *     installExceptionHandler()
 * }
 * ```
 *
 * @param onUnhandled    Optional hook called for non-[DomainException] errors,
 *                       e.g. to log stack traces or send to an error tracker.
 * @param fallbackCode   Error code for unhandled throwables (default `"common.internal_error"`).
 */
fun Application.installExceptionHandler(
    onUnhandled: ((ApplicationCall, Throwable) -> Unit)? = null,
    fallbackCode: String = "common.internal_error",
) {
    install(StatusPages) {
        exception<DomainException> { call: ApplicationCall, cause: DomainException ->
            call.respond(
                HttpStatusCode.fromValue(cause.httpStatus),
                ErrorResponse(ErrorEnvelope.from(cause)),
            )
        }

        exception<Throwable> { call: ApplicationCall, cause: Throwable ->
            onUnhandled?.invoke(call, cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    ErrorEnvelope(
                        code = fallbackCode,
                        message = "An internal error occurred",
                    ),
                ),
            )
        }
    }
}
