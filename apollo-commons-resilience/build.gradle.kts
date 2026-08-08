/**
 * apollo-commons-resilience
 *
 * Circuit breaker, retry with exponential backoff, rate limiter,
 * concurrency bulkhead, and timeout wrapper.
 */
dependencies {
    api(project(":apollo-commons-core"))
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.slf4j:slf4j-api:2.0.17")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("io.mockk:mockk:1.13.13")
}
