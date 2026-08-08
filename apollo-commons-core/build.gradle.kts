/**
 * apollo-commons-core
 *
 * Zero-infrastructure domain primitives shared across Apollo APIs.
 * No Ktor. No JDBC. No AWS. Only the Kotlin stdlib, kotlinx.serialization,
 * kotlinx.coroutines, and SLF4J.
 */
plugins {
    kotlin("plugin.serialization")
}

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.slf4j:slf4j-api:2.0.17")
    implementation("com.github.f4b6a3:ulid-creator:5.2.3")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("io.kotest:kotest-property:5.9.1")
    testImplementation("io.mockk:mockk:1.13.13")
}
