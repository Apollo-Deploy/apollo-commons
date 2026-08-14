package com.apollodeploy.commons.core.error

import kotlinx.serialization.Serializable
import java.net.URI
import java.util.UUID

@Serializable
@JvmInline
value class ProblemInstance(
    val value: String,
) {
    init {
        URI.create(value)
    }

    override fun toString(): String = value

    companion object {
        fun create(): ProblemInstance = ProblemInstance("urn:uuid:${UUID.randomUUID()}")
    }
}
