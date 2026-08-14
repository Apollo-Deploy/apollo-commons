package com.apollodeploy.commons.core.http

class InvalidRequestParameter(
    val name: String,
    val value: String?,
) : IllegalArgumentException("Invalid request parameter: $name")
