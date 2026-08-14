package com.apollodeploy.commons.core.error

data class ValidationIssue(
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

class ValidationException(
    code: ErrorCode,
    val issues: List<ValidationIssue>,
    cause: Throwable? = null,
) : DomainException(code = code, cause = cause) {
    init {
        require(issues.isNotEmpty()) { "Validation exception requires at least one issue" }
    }
}
