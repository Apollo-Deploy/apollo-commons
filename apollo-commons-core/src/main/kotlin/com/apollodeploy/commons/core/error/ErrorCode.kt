package com.apollodeploy.commons.core.error

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class ErrorCode(
    val value: String,
) {
    init {
        require(CODE.matches(value)) { "Invalid error code: $value" }
    }

    override fun toString(): String = value

    private companion object {
        val CODE = Regex("[a-z][a-z0-9_]*(?:\\.[a-z][a-z0-9_]*)+")
    }
}
