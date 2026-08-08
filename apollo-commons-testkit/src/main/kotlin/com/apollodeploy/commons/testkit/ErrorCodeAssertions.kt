package com.apollodeploy.commons.testkit

import com.apollodeploy.commons.core.error.CommonErrors
import com.apollodeploy.commons.core.error.ErrorCode
import com.apollodeploy.commons.core.error.ErrorCodes
import io.kotest.assertions.fail

/**
 * Testkit assertion that guards the boundary rule:
 * **project-specific error code prefixes must not collide with "common" or
 * with each other**.
 *
 * Add this assertion once in a project-level test so it runs on every build.
 * It's cheap, runs in < 1 ms, and prevents the drift where a service
 * accidentally shadows a common code (or another service's code) by reusing
 * its prefix.
 *
 * ## Usage
 * ```kotlin
 * // In a project test file, e.g. ErrorCodePrefixTest.kt:
 * class ErrorCodePrefixTest : FunSpec({
 *     test("error code prefixes have no collisions") {
 *         assertNoPrefixCollision(
 *             DeployErrors,
 *             BillingErrors,
 *         )
 *     }
 * })
 * ```
 *
 * The assertion fails when:
 * - A project prefix equals `"common"` (reserved by [CommonErrors]).
 * - Two project namespaces share the same prefix.
 * - Any code `value` in a project namespace starts with `"common."` — i.e.
 *   someone added a project-specific code to the wrong registry.
 *
 * @param namespaces The project-defined [ErrorCodes] instances to validate.
 */
fun assertNoPrefixCollision(vararg namespaces: ErrorCodes) {
    val reservedPrefix = "common"
    val violations = mutableListOf<String>()

    // 1. No project prefix may equal the reserved "common" prefix
    for (ns in namespaces) {
        if (ns.prefix == reservedPrefix) {
            violations += "ErrorCodes '${ns.prefix}' uses the reserved prefix 'common'. " +
                "Only CommonErrors may use the 'common' prefix."
        }
    }

    // 2. No two project namespaces may share the same prefix
    val prefixCount = namespaces.groupBy { it.prefix }
    for ((prefix, dupes) in prefixCount) {
        if (dupes.size > 1) {
            violations += "Prefix '$prefix' is used by ${dupes.size} ErrorCodes namespaces: " +
                dupes.joinToString { it::class.simpleName ?: it.prefix }
        }
    }

    // 3. No project code value may start with "common."
    for (ns in namespaces) {
        val common = ns.all.filter { it.value.startsWith("common.") }
        if (common.isNotEmpty()) {
            violations += "ErrorCodes '${ns.prefix}' contains codes with the 'common.' prefix: " +
                common.joinToString { it.value } +
                ". Move these to CommonErrors or rename them."
        }
    }

    if (violations.isNotEmpty()) {
        fail(
            buildString {
                appendLine("Error code prefix collision(s) detected:")
                violations.forEach { appendLine("  • $it") }
                appendLine()
                appendLine("Rule: each service owns exactly one prefix (e.g. 'signal', 'deploy').")
                appendLine("      'common' is reserved for CommonErrors in apollo-commons.")
            },
        )
    }
}

/**
 * Asserts that every [ErrorCode] in [namespace] has a unique [ErrorCode.value].
 * Catches copy-paste bugs where two codes accidentally get the same string.
 */
fun assertNoDuplicateCodes(vararg namespaces: ErrorCodes) {
    val violations = mutableListOf<String>()
    for (ns in namespaces) {
        val dupes = ns.all.groupBy { it.value }.filter { (_, v) -> v.size > 1 }
        for ((value, _) in dupes) {
            violations += "Duplicate code '$value' in namespace '${ns.prefix}'"
        }
    }
    if (violations.isNotEmpty()) {
        fail(
            buildString {
                appendLine("Duplicate error codes detected:")
                violations.forEach { appendLine("  • $it") }
            },
        )
    }
}

/**
 * Asserts that [code] is registered in [namespace]. Useful in unit tests to
 * catch typos in code definitions before they reach production.
 */
fun assertCodeRegistered(code: ErrorCode, namespace: ErrorCodes) {
    if (!namespace.all.contains(code)) {
        fail("ErrorCode '${code.value}' is not registered in namespace '${namespace.prefix}'")
    }
}
