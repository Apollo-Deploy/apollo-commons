/**
 * apollo-commons-validation
 *
 * JSON Schema validation that maps violations to ValidationException
 * with structured ValidationIssue details.
 */
plugins {
    kotlin("plugin.serialization")
}

dependencies {
    api(project(":apollo-commons-core"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("org.slf4j:slf4j-api:2.0.17")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
}
