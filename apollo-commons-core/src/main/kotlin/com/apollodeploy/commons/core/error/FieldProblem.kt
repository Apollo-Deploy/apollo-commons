package com.apollodeploy.commons.core.error

import kotlinx.serialization.Serializable

/**
 * Validation error extension used by Apollo problem types.
 *
 * [pointer] is a JSON Pointer URI fragment such as `#/subject`.
 */
@Serializable
data class FieldProblem(
    val detail: String,
    val pointer: String,
) {
    init {
        require(detail.isNotBlank()) { "Validation detail must not be blank" }
        require(pointer == "#" || pointer.startsWith("#/")) {
            "Validation pointer must be a JSON Pointer URI fragment: $pointer"
        }
    }
}
