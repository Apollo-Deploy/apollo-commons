/**
 * apollo-commons-observability
 *
 * Structured logging plugin, Prometheus metrics route, health-check
 * aggregator, and audit event emitter.
 */
dependencies {
    api(project(":apollo-commons-core"))
    api("io.ktor:ktor-server-core:3.4.2")
    api("io.ktor:ktor-server-call-logging:3.4.2")
    api("org.slf4j:slf4j-api:2.0.17")
    api("io.micrometer:micrometer-core:1.14.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    compileOnly("com.zaxxer:HikariCP:6.2.1")
    compileOnly("io.lettuce:lettuce-core:6.5.4.RELEASE")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("io.ktor:ktor-server-test-host:3.4.2")
    testImplementation("io.ktor:ktor-server-netty:3.4.2")
}
