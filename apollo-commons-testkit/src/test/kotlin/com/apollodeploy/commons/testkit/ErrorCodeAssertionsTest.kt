package com.apollodeploy.commons.testkit

import com.apollodeploy.commons.core.error.ErrorCode
import io.kotest.assertions.throwables.shouldNotThrow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec

class ErrorCodeAssertionsTest :
    FunSpec({
        test("accepts unique codes in the requested namespace") {
            shouldNotThrow<AssertionError> {
                assertValidErrorCodes(
                    "signal",
                    listOf(
                        ErrorCode("signal.device_offline"),
                        ErrorCode("signal.delivery_failed"),
                    ),
                )
            }
        }

        test("rejects the reserved common namespace") {
            shouldThrow<IllegalArgumentException> {
                assertValidErrorCodes("common", listOf(ErrorCode("common.internal_error")))
            }
        }

        test("rejects codes outside the requested namespace") {
            shouldThrow<AssertionError> {
                assertValidErrorCodes("signal", listOf(ErrorCode("deploy.failed")))
            }
        }

        test("rejects duplicate code values") {
            shouldThrow<AssertionError> {
                assertValidErrorCodes(
                    "signal",
                    listOf(
                        ErrorCode("signal.failed"),
                        ErrorCode("signal.failed"),
                    ),
                )
            }
        }
    })
