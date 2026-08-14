package com.apollodeploy.commons.core.error

import kotlinx.serialization.Serializable
import java.net.URI

@Serializable
@JvmInline
value class ProblemType(
    val value: String,
) {
    init {
        require(URI.create(value).isAbsolute) { "Problem type must be an absolute URI: $value" }
    }

    override fun toString(): String = value
}
