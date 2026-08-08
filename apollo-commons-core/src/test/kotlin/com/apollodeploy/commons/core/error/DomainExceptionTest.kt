package com.apollodeploy.commons.core.error

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

class DomainExceptionTest : FunSpec({

    test("NotFoundException has correct HTTP status and code") {
        val ex = NotFoundException(message = "Widget not found")
        ex.httpStatus shouldBe 404
        ex.code shouldBe CommonErrors.NotFound
        ex.retryable shouldBe false
    }

    test("ValidationException carries FieldErrors") {
        val ex = ValidationException(
            fields = listOf(
                FieldError("name", "must not be blank"),
                FieldError("email", "must be a valid email", "invalid_format"),
            ),
        )
        ex.httpStatus shouldBe 422
        ex.fields shouldHaveSize 2
        ex.fields[0].field shouldBe "name"
        ex.fields[1].code shouldBe "invalid_format"
    }

    test("ValidationException details map contains fields key") {
        val ex = ValidationException(
            fields = listOf(FieldError("x", "bad")),
        )
        ex.details?.containsKey("fields") shouldBe true
    }

    test("RateLimitException includes retryAfterSeconds in details") {
        val ex = RateLimitException(retryAfterSeconds = 60L)
        ex.httpStatus shouldBe 429
        ex.retryable shouldBe true
        ex.details?.get("retryAfterSeconds") shouldBe 60L
    }

    test("validate{} DSL throws ValidationException on violation") {
        val ex = shouldThrow<ValidationException> {
            validate {
                field("name", "must not be blank")
            }
        }
        ex.fields shouldHaveSize 1
        ex.fields[0].field shouldBe "name"
    }

    test("validate{} DSL does not throw when no violations") {
        validate {
            require(true, "field", "never")
        }
    }

    test("validate{} DSL collects multiple violations") {
        val ex = shouldThrow<ValidationException> {
            validate {
                field("a", "bad a")
                field("b", "bad b")
                field("c", "bad c")
            }
        }
        ex.fields shouldHaveSize 3
    }

    test("ErrorEnvelope.from maps DomainException correctly") {
        val ex = NotFoundException(message = "Resource gone")
        val env = ErrorEnvelope.from(ex)
        env.code shouldBe "common.not_found"
        env.message shouldBe "Resource gone"
        env.retryable shouldBe false
    }

    test("custom ErrorCode is carried through") {
        val customErrors = object : ErrorCodes("myservice") {
            val Gone = code("gone", httpStatus = 410)
        }
        val ex = ConflictException(code = customErrors.Gone, message = "It is gone")
        ex.httpStatus shouldBe 410
        ex.code.value shouldBe "myservice.gone"
    }
})
