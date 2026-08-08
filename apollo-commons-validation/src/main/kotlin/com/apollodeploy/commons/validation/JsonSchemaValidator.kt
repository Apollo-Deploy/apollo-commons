package com.apollodeploy.commons.validation

import com.apollodeploy.commons.core.error.CommonErrors
import com.apollodeploy.commons.core.error.ErrorCode
import com.apollodeploy.commons.core.error.FieldError
import com.apollodeploy.commons.core.error.ValidationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Lightweight structural JSON schema validator.
 *
 * Validates a [JsonElement] against a minimal schema language:
 *
 * | Schema key    | Description                                   |
 * |---------------|-----------------------------------------------|
 * | `type`        | `"string"`, `"number"`, `"boolean"`, `"object"`, `"array"`, `"null"` |
 * | `required`    | Array of required object property names       |
 * | `properties`  | Map of property name → sub-schema             |
 * | `minLength`   | Minimum string length (inclusive)             |
 * | `maxLength`   | Maximum string length (inclusive)             |
 * | `minimum`     | Minimum numeric value (inclusive)             |
 * | `maximum`     | Maximum numeric value (inclusive)             |
 * | `enum`        | Value must be one of the listed primitives    |
 * | `pattern`     | String must match this regex                  |
 *
 * This is intentionally not a full JSON Schema implementation — it covers the
 * subset needed for API request validation. For complex schemas, use a
 * dedicated library and implement [SchemaValidator] to wrap it.
 *
 * ## Usage
 * ```kotlin
 * val schema = Json.parseToJsonElement("""
 *   {
 *     "type": "object",
 *     "required": ["name", "email"],
 *     "properties": {
 *       "name":  { "type": "string", "minLength": 1, "maxLength": 100 },
 *       "email": { "type": "string", "pattern": ".+@.+" }
 *     }
 *   }
 * """)
 *
 * val validator = JsonSchemaValidator(schema)
 * validator.validateOrThrow(requestBody)   // throws ValidationException on failure
 * val result = validator.validate(requestBody)   // ValidationResult
 * ```
 */
class JsonSchemaValidator(
    private val schema: JsonElement,
    private val errorCode: ErrorCode = CommonErrors.ValidationFailed,
) : SchemaValidator {

    /** Validates [value] and returns a [ValidationResult]. Never throws. */
    override fun validate(value: JsonElement): ValidationResult {
        val errors = mutableListOf<FieldError>()
        validateNode(schema, value, path = "", errors)
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    /**
     * Validates [value]; throws [ValidationException] when invalid.
     *
     * @throws ValidationException with structured [FieldError] list.
     */
    override fun validateOrThrow(value: JsonElement) {
        val result = validate(value)
        if (result is ValidationResult.Invalid) {
            throw ValidationException(code = errorCode, fields = result.errors)
        }
    }

    // ── Internal recursive validator ─────────────────────────────────────────

    private fun validateNode(
        schema: JsonElement,
        value: JsonElement,
        path: String,
        errors: MutableList<FieldError>,
    ) {
        if (schema !is JsonObject) return
        val fieldPath = path.ifEmpty { "(root)" }

        // type check
        schema["type"]?.let { typeEl ->
            val expected = (typeEl as? JsonPrimitive)?.content ?: return@let
            val actualType = value.typeName()
            if (!typeMatches(expected, actualType)) {
                errors += FieldError(fieldPath, "expected type '$expected', got '$actualType'", "type")
                return // no point checking children when type is wrong
            }
        }

        if (value is JsonNull) return // null passes further checks

        // enum
        schema["enum"]?.let { enumEl ->
            if (enumEl is JsonArray) {
                if (enumEl.none { it == value }) {
                    val allowed = enumEl.joinToString { it.toString() }
                    errors += FieldError(fieldPath, "must be one of: $allowed", "enum")
                }
            }
        }

        // string constraints
        if (value is JsonPrimitive && value.isStringValue()) {
            val str = value.content
            schema["minLength"]?.let {
                if ((it as? JsonPrimitive)?.content?.toLongOrNull()?.let { min -> str.length < min } ==
                    true
                ) {
                    errors += FieldError(fieldPath, "must be at least ${(it as JsonPrimitive).content} characters", "minLength")
                }
            }
            schema["maxLength"]?.let {
                if ((it as? JsonPrimitive)?.content?.toLongOrNull()?.let { max -> str.length > max } ==
                    true
                ) {
                    errors += FieldError(fieldPath, "must be at most ${(it as JsonPrimitive).content} characters", "maxLength")
                }
            }
            schema["pattern"]?.let { patEl ->
                val pat = (patEl as? JsonPrimitive)?.content ?: return@let
                if (!Regex(pat).containsMatchIn(str)) errors += FieldError(fieldPath, "must match pattern '$pat'", "pattern")
            }
        }

        // number constraints
        if (value is JsonPrimitive && value.content.toDoubleOrNull() != null) {
            val num = value.content.toDouble()
            schema["minimum"]?.let {
                if ((it as? JsonPrimitive)?.content?.toDoubleOrNull()?.let { min -> num < min } ==
                    true
                ) {
                    errors += FieldError(fieldPath, "must be >= ${(it as JsonPrimitive).content}", "minimum")
                }
            }
            schema["maximum"]?.let {
                if ((it as? JsonPrimitive)?.content?.toDoubleOrNull()?.let { max -> num > max } ==
                    true
                ) {
                    errors += FieldError(fieldPath, "must be <= ${(it as JsonPrimitive).content}", "maximum")
                }
            }
        }

        // object properties and required
        if (value is JsonObject) {
            schema["required"]?.let { reqEl ->
                if (reqEl is JsonArray) {
                    for (reqField in reqEl) {
                        val key = (reqField as? JsonPrimitive)?.content ?: continue
                        val childPath = if (path.isEmpty()) key else "$path.$key"
                        if (!value.containsKey(key)) errors += FieldError(childPath, "is required", "required")
                    }
                }
            }
            (schema["properties"] as? JsonObject)?.let { propsSchema ->
                for ((key, subSchema) in propsSchema) {
                    val child = value[key] ?: continue
                    val childPath = if (path.isEmpty()) key else "$path.$key"
                    validateNode(subSchema, child, childPath, errors)
                }
            }
        }

        // array items
        if (value is JsonArray) {
            schema["items"]?.let { itemSchema ->
                value.forEachIndexed { i, item ->
                    validateNode(itemSchema, item, "$path[$i]", errors)
                }
            }
        }
    }

    private fun JsonElement.typeName(): String = when (this) {
        is JsonNull -> "null"
        is JsonArray -> "array"
        is JsonObject -> "object"
        is JsonPrimitive -> when {
            content == "true" || content == "false" -> "boolean"
            content.toDoubleOrNull() != null -> "number"
            else -> "string"
        }
    }

    private fun typeMatches(expected: String, actual: String): Boolean =
        expected == actual || (expected == "number" && actual == "number")

    private fun JsonPrimitive.isStringValue(): Boolean {
        val raw = toString()
        return raw.startsWith('"')
    }
}

// ─── Interfaces ───────────────────────────────────────────────────────────────

interface SchemaValidator {
    fun validate(value: JsonElement): ValidationResult
    fun validateOrThrow(value: JsonElement)
}

sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val errors: List<FieldError>) : ValidationResult()

    val isValid: Boolean get() = this is Valid
}

// ─── Convenience extension ────────────────────────────────────────────────────

/** Parses [json] and validates it. */
fun SchemaValidator.validateString(json: String): ValidationResult =
    validate(Json.parseToJsonElement(json))

fun SchemaValidator.validateStringOrThrow(json: String) =
    validateOrThrow(Json.parseToJsonElement(json))
