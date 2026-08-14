package com.apollodeploy.commons.security.hmac

import com.apollodeploy.commons.core.error.ApiProblem
import com.apollodeploy.commons.core.error.CommonErrors
import com.apollodeploy.commons.core.error.ProblemInstance
import com.apollodeploy.commons.core.error.ProblemType
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.install
import io.ktor.server.plugins.callid.callId
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.RouteSelector
import io.ktor.server.routing.RouteSelectorEvaluation
import io.ktor.server.routing.RoutingResolveContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Ktor route-scoped plugin enforcing HMAC-SHA256 signed service-to-service
 * requests.
 *
 * ## Wire protocol
 *
 * Callers must include:
 * ```
 * x-internal-timestamp : <unix-epoch-seconds>
 * x-internal-signature : hex(hmac-sha256(secret, "METHOD\nPATH\nTIMESTAMP"))
 * ```
 *
 * The guard rejects requests when:
 * - Either header is missing.
 * - The timestamp is malformed or outside ±[maxSkewSeconds] of server time.
 * - The HMAC signature doesn't match (constant-time comparison).
 *
 * ## Usage
 * ```kotlin
 * route("/internal/my-service") {
 *     internalOnly(AppConfig.internalServiceSecret) {
 *         get("/status") { call.respond("ok") }
 *     }
 * }
 * ```
 *
 * @param serviceSecret  Shared HMAC secret; must be non-blank.
 * @param maxSkewSeconds Replay-protection window (default ±5 min).
 * @throws IllegalArgumentException at install time if [serviceSecret] is blank.
 */
fun Route.internalOnly(
    serviceSecret: String,
    maxSkewSeconds: Long = 300L,
    block: Route.() -> Unit,
): Route {
    val child = createChild(InternalGuardSelector)
    child.install(InternalGuardPlugin) {
        secret = serviceSecret
        skewSeconds = maxSkewSeconds
    }
    child.block()
    return child
}

// ─── Plugin ───────────────────────────────────────────────────────────────────

private const val HEADER_TIMESTAMP = "x-internal-timestamp"
private const val HEADER_SIGNATURE = "x-internal-signature"
private const val SIG_HEX_LEN = 64 // HMAC-SHA256 → 32 bytes → 64 hex chars
private const val PROBLEM_BASE_URI = "https://apollodeploy.com/problems/"

private val ProblemJsonContentType = ContentType("application", "problem+json")

private val ProblemJson =
    Json {
        encodeDefaults = false
        explicitNulls = false
    }

private class GuardConfig {
    var secret: String = ""
    var skewSeconds: Long = 300L
}

private val InternalGuardPlugin =
    createRouteScopedPlugin(
        name = "InternalGuardPlugin",
        createConfiguration = ::GuardConfig,
    ) {
        val signer =
            run {
                val s = pluginConfig.secret
                require(s.isNotBlank()) {
                    "InternalGuardPlugin: serviceSecret must not be blank"
                }
                HmacSigner(s)
            }
        val maxSkew = pluginConfig.skewSeconds

        onCall { call ->
            val method = call.request.httpMethod.value
            val path = normalizePath(call.request.path())
            val tsRaw = call.request.headers[HEADER_TIMESTAMP]
            val sig = call.request.headers[HEADER_SIGNATURE]

            suspend fun reject(message: String) {
                call.response.headers.append("X-Internal-Guard", "rejected")
                val code = CommonErrors.Unauthorized
                val problem =
                    ApiProblem(
                        type =
                            ProblemType(
                                PROBLEM_BASE_URI + code.value.replace('.', '/').replace('_', '-'),
                            ),
                        title = "Unauthorized",
                        status = HttpStatusCode.Unauthorized.value,
                        detail = message,
                        instance = ProblemInstance.create(),
                        code = code,
                        requestId = call.callId,
                    )
                call.respondBytes(
                    bytes = ProblemJson.encodeToString(problem).encodeToByteArray(),
                    contentType = ProblemJsonContentType,
                    status = HttpStatusCode.Unauthorized,
                )
            }

            if (tsRaw == null || sig == null) {
                reject("Missing authentication headers")
                return@onCall
            }

            if (sig.length != SIG_HEX_LEN || !sig.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                reject("Invalid signature format")
                return@onCall
            }

            val ts = parseEpochSeconds(tsRaw)
            if (ts == null) {
                reject("Invalid timestamp")
                return@onCall
            }

            val now = System.currentTimeMillis() / 1000L
            if (!skewOk(now, ts, maxSkew)) {
                reject("Request expired")
                return@onCall
            }

            if (!signer.verify("$method\n$path\n$ts", sig)) {
                reject("Invalid signature")
                return@onCall
            }
        }
    }

// ─── Helpers ──────────────────────────────────────────────────────────────────

internal fun parseEpochSeconds(raw: String): Long? {
    if (raw.isEmpty() || raw.length > 19) return null
    val v = raw.toLongOrNull() ?: return null
    return if (v < 0) null else v
}

internal fun skewOk(
    now: Long,
    ts: Long,
    maxSkew: Long,
): Boolean {
    val diff = if (now >= ts) saturatingSub(now, ts) else saturatingSub(ts, now)
    return diff <= maxSkew
}

private fun saturatingSub(
    a: Long,
    b: Long,
): Long {
    val r = a - b
    return if (((a xor b) < 0) && ((a xor r) < 0)) Long.MAX_VALUE else r
}

internal fun normalizePath(raw: String): String {
    val collapsed = raw.replace(Regex("/{2,}"), "/")
    return if (collapsed.length > 1 && collapsed.endsWith("/")) collapsed.dropLast(1) else collapsed
}

// ─── Transparent route selector ───────────────────────────────────────────────

private object InternalGuardSelector : RouteSelector() {
    override suspend fun evaluate(
        context: RoutingResolveContext,
        segmentIndex: Int,
    ): RouteSelectorEvaluation = RouteSelectorEvaluation.Transparent

    override fun toString() = "(internal-guard)"
}
