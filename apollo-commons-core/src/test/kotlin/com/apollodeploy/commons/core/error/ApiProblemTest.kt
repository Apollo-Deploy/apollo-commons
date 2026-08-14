package com.apollodeploy.commons.core.error

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApiProblemTest {
    private val json =
        Json {
            encodeDefaults = false
            explicitNulls = false
        }

    @Test
    fun `serializes RFC members and Apollo extensions as JSON strings`() {
        val problem =
            ApiProblem(
                type = ProblemType("https://apollodeploy.com/problems/email/not-found"),
                title = "Email not found",
                status = 404,
                instance = ProblemInstance("urn:uuid:123e4567-e89b-12d3-a456-426614174000"),
                code = ErrorCode("email.not_found"),
                requestId = "req-123",
            )

        val body = json.encodeToString(problem)

        assertTrue(body.contains("\"type\":\"https://apollodeploy.com/problems/email/not-found\""))
        assertTrue(body.contains("\"status\":404"))
        assertTrue(body.contains("\"code\":\"email.not_found\""))
        assertTrue(body.contains("\"requestId\":\"req-123\""))
        assertFalse(body.contains("\"detail\""))
        assertFalse(body.contains("\"errors\""))
    }

    @Test
    fun `rejects invalid error codes`() {
        assertFailsWith<IllegalArgumentException> {
            ErrorCode("email..not_found")
        }
    }

    @Test
    fun `problem type must be absolute`() {
        assertFailsWith<IllegalArgumentException> {
            ProblemType("/problems/email/not-found")
        }
    }

    @Test
    fun `field problem requires JSON pointer fragment`() {
        val field =
            FieldProblem(
                detail = "Subject is required.",
                pointer = "#/subject",
            )

        assertEquals("#/subject", field.pointer)

        assertFailsWith<IllegalArgumentException> {
            FieldProblem("Invalid", "subject")
        }
    }
}
