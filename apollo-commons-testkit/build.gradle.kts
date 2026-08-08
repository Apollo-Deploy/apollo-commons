/**
 * apollo-commons-testkit
 *
 * Test utilities: FakeClock, HMAC signing helpers, prefix-collision lint,
 * RLS test fixtures, and audit event assertions.
 * Test-scoped only — never appears in production classpaths.
 */
dependencies {
    api(project(":apollo-commons-core"))
    api(project(":apollo-commons-security"))
    api("io.kotest:kotest-runner-junit5:5.9.1")
    api("io.kotest:kotest-assertions-core:5.9.1")
    api("io.kotest:kotest-property:5.9.1")
    api("io.mockk:mockk:1.13.13")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    compileOnly("org.postgresql:postgresql:42.7.7")
    compileOnly("org.testcontainers:postgresql:1.20.5")
}
