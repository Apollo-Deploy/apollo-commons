package com.apollodeploy.commons.core.error

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith

class ErrorCodeTest : FunSpec({

    // ── CommonErrors ──────────────────────────────────────────────────────────

    test("CommonErrors codes have correct prefix") {
        CommonErrors.NotFound.value shouldStartWith "common."
        CommonErrors.ValidationFailed.value shouldBe "common.validation_failed"
        CommonErrors.InternalError.value shouldBe "common.internal_error"
    }

    test("CommonErrors HTTP statuses are correct") {
        CommonErrors.NotFound.httpStatus shouldBe 404
        CommonErrors.Unauthorized.httpStatus shouldBe 401
        CommonErrors.Forbidden.httpStatus shouldBe 403
        CommonErrors.ValidationFailed.httpStatus shouldBe 422
        CommonErrors.Conflict.httpStatus shouldBe 409
        CommonErrors.RateLimited.httpStatus shouldBe 429
        CommonErrors.ServiceUnavailable.httpStatus shouldBe 503
        CommonErrors.Timeout.httpStatus shouldBe 504
        CommonErrors.InternalError.httpStatus shouldBe 500
    }

    test("RateLimited and ServiceUnavailable are retryable") {
        CommonErrors.RateLimited.retryable shouldBe true
        CommonErrors.ServiceUnavailable.retryable shouldBe true
        CommonErrors.Timeout.retryable shouldBe true
    }

    test("non-retryable codes have retryable = false") {
        CommonErrors.NotFound.retryable shouldBe false
        CommonErrors.ValidationFailed.retryable shouldBe false
    }

    // ── Custom ErrorCodes extension ───────────────────────────────────────────

    test("ErrorCodes subclass creates namespaced codes") {
        val errors = object : ErrorCodes("deploy") {
            val QuotaExceeded = code("quota_exceeded", httpStatus = 422)
            val NotFound = code("not_found", httpStatus = 404)
        }
        errors.QuotaExceeded.value shouldBe "deploy.quota_exceeded"
        errors.QuotaExceeded.httpStatus shouldBe 422
        errors.NotFound.value shouldBe "deploy.not_found"
    }

    test("ErrorCodes.all contains every declared code") {
        val errors = object : ErrorCodes("test") {
            val A = code("a", httpStatus = 400)
            val B = code("b", httpStatus = 404)
        }
        errors.all.size shouldBe 2
        errors.all.map { it.value } shouldBe listOf("test.a", "test.b")
    }

    test("code suffix with dot throws") {
        shouldThrow<IllegalArgumentException> {
            object : ErrorCodes("x") {
                val Bad = code("has.dot")
            }
        }
    }

    test("blank suffix throws") {
        shouldThrow<IllegalArgumentException> {
            object : ErrorCodes("x") {
                val Bad = code("")
            }
        }
    }
})
