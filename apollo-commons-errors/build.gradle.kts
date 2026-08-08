/**
 * apollo-commons-errors
 *
 * Ktor StatusPages wiring that translates DomainException subtypes into
 * ErrorResponse JSON. Thin transport glue — logic lives in commons-core.
 */
dependencies {
    api(project(":apollo-commons-core"))
    api("io.ktor:ktor-server-core:3.4.2")
    api("io.ktor:ktor-server-status-pages:3.4.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("io.ktor:ktor-server-test-host:3.4.2")
    testImplementation("io.ktor:ktor-server-netty:3.4.2")
    testImplementation("io.ktor:ktor-server-content-negotiation:3.4.2")
    testImplementation("io.ktor:ktor-serialization-kotlinx-json:3.4.2")
}
