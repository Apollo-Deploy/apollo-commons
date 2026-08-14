package com.apollodeploy.commons.testkit

import com.apollodeploy.commons.core.error.ErrorCode
import io.kotest.assertions.fail

/**
 * Verifies that every code is unique and belongs to the expected namespace.
 *
 * The new error system uses explicit, fully-qualified [ErrorCode] values rather
 * than mutable namespace registries. Pass each service's declared codes here.
 */
fun assertValidErrorCodes(
    namespace: String,
    codes: Collection<ErrorCode>,
) {
    require(namespace.matches(Regex("[a-z][a-z0-9_]*"))) {
        "Invalid error-code namespace: $namespace"
    }
    require(namespace != "common") {
        "The 'common' namespace is reserved for Apollo Commons"
    }

    val invalid = codes.filterNot { it.value.startsWith("$namespace.") }
    val duplicates = codes.groupBy(ErrorCode::value).filterValues { it.size > 1 }.keys

    if (invalid.isNotEmpty() || duplicates.isNotEmpty()) {
        fail(
            buildString {
                invalid.forEach {
                    appendLine("Error code '${it.value}' is outside namespace '$namespace'.")
                }
                duplicates.forEach {
                    appendLine("Duplicate error code '$it'.")
                }
            },
        )
    }
}
