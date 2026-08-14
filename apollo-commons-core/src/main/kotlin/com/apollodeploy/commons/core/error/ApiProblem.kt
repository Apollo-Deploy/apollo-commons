package com.apollodeploy.commons.core.error

import kotlinx.serialization.Serializable

/**
 * RFC 9457 Problem Details response.
 *
 * [code], [requestId], and [errors] are Apollo extensions.
 * [type] is the canonical problem-type identifier.
 */
@Serializable
data class ApiProblem(
    val type: ProblemType,
    val title: String,
    val status: Int,
    val detail: String? = null,
    val instance: ProblemInstance? = null,
    val code: ErrorCode,
    val requestId: String? = null,
    val errors: List<FieldProblem>? = null,
) {
    init {
        require(title.isNotBlank()) { "Problem title must not be blank" }
        require(status in 100..599) { "Problem status must be a valid HTTP status code: $status" }
        require(detail == null || detail.isNotBlank()) { "Problem detail must not be blank" }
        require(errors == null || errors.isNotEmpty()) { "Problem errors must be null or non-empty" }
    }
}
