package com.apollodeploy.commons.core.error

object CommonErrors {
    val InternalError = ErrorCode("common.internal_error")
    val Unauthorized = ErrorCode("common.unauthorized")
    val ServiceUnavailable = ErrorCode("common.service_unavailable")
    val ValidationFailed = ErrorCode("common.validation_failed")
}
