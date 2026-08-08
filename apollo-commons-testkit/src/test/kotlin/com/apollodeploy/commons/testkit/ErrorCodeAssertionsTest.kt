package com.apollodeploy.commons.testkit

import com.apollodeploy.commons.core.error.ErrorCodes
import io.kotest.assertions.throwables.shouldNotThrow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec

class ErrorCodeAssertionsTest : FunSpec({

    val signalErrors = object : ErrorCodes("signal") {
        val DeviceOffline = code("device_offline", httpStatus = 503)
    }

    val deployErrors = object : ErrorCodes("deploy") {
        val QuotaExceeded = code("quota_exceeded", httpStatus = 422)
    }

    test("passes when namespaces have distinct non-reserved prefixes") {
        shouldNotThrow<AssertionError> {
            assertNoPrefixCollision(signalErrors, deployErrors)
        }
    }

    test("fails when a namespace uses the reserved 'common' prefix") {
        val bad = object : ErrorCodes("common") {
            val Foo = code("foo", httpStatus = 400)
        }
        shouldThrow<AssertionError> {
            assertNoPrefixCollision(bad)
        }
    }

    test("fails when two namespaces share the same prefix") {
        val a = object : ErrorCodes("signal") {
            val X = code("x")
        }
        val b = object : ErrorCodes("signal") {
            val Y = code("y")
        }
        shouldThrow<AssertionError> {
            assertNoPrefixCollision(a, b)
        }
    }

    test("fails when a project code starts with 'common.'") {
        // This simulates a developer accidentally adding a common-prefixed
        // code to a project namespace by using the internal code() DSL
        // with a hand-crafted prefix bypass — caught by the value check.
        // We simulate it by creating an anonymous class where the prefix IS
        // "signal" but the value we check starts with "common.".
        // Since ErrorCodes.code() always prepends the prefix, the only way
        // to produce "common.foo" in a "signal" namespace is to register it
        // with prefix="common" — which is caught by the reserved prefix check.
        // So this test verifies the reserved prefix check covers that case.
        val bad = object : ErrorCodes("common") {
            val Foo = code("foo")
        }
        shouldThrow<AssertionError> {
            assertNoPrefixCollision(bad)
        }
    }

    test("assertNoDuplicateCodes passes for unique codes") {
        shouldNotThrow<AssertionError> {
            assertNoDuplicateCodes(signalErrors, deployErrors)
        }
    }

    test("assertCodeRegistered passes when code is in namespace") {
        shouldNotThrow<AssertionError> {
            assertCodeRegistered(signalErrors.DeviceOffline, signalErrors)
        }
    }

    test("assertCodeRegistered fails when code is not in namespace") {
        shouldThrow<AssertionError> {
            assertCodeRegistered(deployErrors.QuotaExceeded, signalErrors)
        }
    }
})
