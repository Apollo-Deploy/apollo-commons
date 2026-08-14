package com.apollodeploy.commons.ai

/** Scope marker for the agent DSL — keeps nested blocks from leaking receivers. */
@DslMarker
@Target(AnnotationTarget.CLASS, AnnotationTarget.TYPE)
annotation class AiDsl
