/**
 * apollo-commons-security
 *
 * HMAC internal route guard, JWT/session auth, webhook signing,
 * and constant-time comparison utilities.
 */
dependencies {
    api(project(":apollo-commons-core"))
    api("io.ktor:ktor-server-core:3.4.2")
    api("io.ktor:ktor-server-auth:3.4.2")
    api("io.ktor:ktor-client-core:3.4.2")
    implementation("com.auth0:java-jwt:4.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.slf4j:slf4j-api:2.0.17")
    compileOnly("io.lettuce:lettuce-core:6.5.4.RELEASE")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("io.ktor:ktor-server-test-host:3.4.2")
    testImplementation("io.ktor:ktor-server-netty:3.4.2")
    testImplementation("io.ktor:ktor-server-content-negotiation:3.4.2")
    testImplementation("io.ktor:ktor-serialization-kotlinx-json:3.4.2")
}
