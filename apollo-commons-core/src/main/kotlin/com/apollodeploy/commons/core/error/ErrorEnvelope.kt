package com.apollodeploy.commons.core.error

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer

/**
 * Canonical wire shape for all error responses across Apollo APIs.
 *
 * Every error response, regardless of origin, serialises to:
 * ```json
 * {
 *   "error": {
 *     "code":    "common.not_found",
 *     "message": "Resource not found",
 *     "details": { "resourceId": "con_01J..." },
 *     "retryable": false
 *   }
 * }
 * ```
 *
 * The outer `{ "error": ... }` wrapper is produced by [ErrorResponse].
 * Use [ErrorEnvelope] directly when embedding in a larger response body.
 */
@Serializable
data class ErrorEnvelope(
    /** Machine-readable error code, e.g. `"common.not_found"`. */
    val code: String,
    /** Human-readable description of the error. */
    val message: String,
    /** Structured context — field violations, resource IDs, limits, etc. */
    val details: Map<
        String,
        @Serializable(with = AnySerializer::class)
        Any?
        >? = null,
    /** Whether the client should retry the request. */
    val retryable: Boolean = false,
) {
    companion object {
        fun from(ex: DomainException): ErrorEnvelope = ErrorEnvelope(
            code = ex.code.value,
            message = ex.message ?: "An error occurred",
            details = ex.details,
            retryable = ex.retryable,
        )
    }
}

/**
 * Top-level API error response wrapper.
 *
 * Wraps [ErrorEnvelope] under an `"error"` key so client SDKs can distinguish
 * error responses from success responses structurally without inspecting HTTP
 * status codes.
 */
@Serializable
data class ErrorResponse(val error: ErrorEnvelope)

// ─── AnySerializer ────────────────────────────────────────────────────────────

/**
 * kotlinx.serialization [KSerializer] for `Any?` values in error detail maps.
 * Handles primitives, strings, booleans, nested maps, and lists.
 */
internal object AnySerializer : KSerializer<Any?> {
    override val descriptor = PrimitiveSerialDescriptor("Any", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Any?) {
        when (value) {
            null -> encoder.encodeNullableSerializableValue(serializer<String?>(), null)
            is String -> encoder.encodeString(value)
            is Number -> encoder.encodeString(value.toString())
            is Boolean -> encoder.encodeString(value.toString())
            is Map<*, *> -> (encoder as JsonEncoder).encodeJsonElement(value.toJsonElement())
            is List<*> -> (encoder as JsonEncoder).encodeJsonElement(value.toJsonElement())
            else -> encoder.encodeString(value.toString())
        }
    }

    override fun deserialize(decoder: Decoder): Any? =
        (decoder as JsonDecoder).decodeJsonElement().toAnyValue()

    private fun Any.toJsonElement(): JsonElement = when (this) {
        is Map<*, *> -> JsonObject(
            mapKeys { it.key.toString() }.mapValues { (it.value as Any).toJsonElement() },
        )
        is List<*> -> JsonArray(map { (it as Any).toJsonElement() })
        is String -> JsonPrimitive(this)
        is Number -> JsonPrimitive(this)
        is Boolean -> JsonPrimitive(this)
        null -> JsonNull
        else -> JsonPrimitive(toString())
    }

    private fun JsonElement.toAnyValue(): Any? = when (this) {
        is JsonNull -> null
        is JsonPrimitive -> {
            // Detect strings by checking if the raw JSON representation is quoted —
            // avoids the @ExperimentalSerializationApi isString extension property.
            val raw = toString()
            if (raw.startsWith('"')) {
                content
            } else {
                content.toLongOrNull() ?: content.toDoubleOrNull()
                    ?: content.toBooleanStrictOrNull() ?: content
            }
        }
        is JsonArray -> map { it.toAnyValue() }
        is JsonObject -> mapValues { it.value.toAnyValue() }
    }
}
