package com.apollodeploy.commons.core.http

import io.ktor.server.application.ApplicationCall

fun ApplicationCall.requireParameter(name: String): String =
    parameters[name]?.takeIf(String::isNotBlank)
        ?: throw InvalidRequestParameter(name, parameters[name])

fun ApplicationCall.queryInt(
    name: String,
    default: Int,
    range: IntRange? = null,
): Int =
    queryParameter(
        name = name,
        default = default,
        parse = String::toIntOrNull,
        valid = { range == null || it in range },
    )

fun ApplicationCall.queryLong(
    name: String,
    default: Long,
    range: LongRange? = null,
): Long =
    queryParameter(
        name = name,
        default = default,
        parse = String::toLongOrNull,
        valid = { range == null || it in range },
    )

private inline fun <T> ApplicationCall.queryParameter(
    name: String,
    default: T,
    parse: (String) -> T?,
    valid: (T) -> Boolean,
): T {
    val raw = request.queryParameters[name] ?: return default
    val value = parse(raw)
    if (value == null || !valid(value)) {
        throw InvalidRequestParameter(name, raw)
    }
    return value
}
