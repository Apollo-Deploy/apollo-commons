/**
 * apollo-commons-core
 *
 * Apollo API primitives, including RFC 9457 problem responses and the Ktor
 * StatusPages adapter. No JDBC. No AWS.
 */
plugins {
    kotlin("plugin.serialization")
}

dependencies {
    api("io.ktor:ktor-server-core:3.4.2")
    api("io.ktor:ktor-server-status-pages:3.4.2")
    api("io.ktor:ktor-server-call-id:3.4.2")
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.slf4j:slf4j-api:2.0.17")
    implementation("com.github.f4b6a3:ulid-creator:5.2.3")

    testImplementation(kotlin("test"))
    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("io.kotest:kotest-property:5.9.1")
    testImplementation("io.mockk:mockk:1.13.13")
}
