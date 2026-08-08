/**
 * apollo-commons-data
 *
 * HikariCP pool presets, idempotent migration helpers, and RLS test harness.
 */
dependencies {
    api(project(":apollo-commons-core"))
    api("com.zaxxer:HikariCP:6.2.1")
    compileOnly("org.postgresql:postgresql:42.7.7")
    implementation("org.slf4j:slf4j-api:2.0.17")

    testImplementation("io.kotest:kotest-runner-junit5:5.9.1")
    testImplementation("io.kotest:kotest-assertions-core:5.9.1")
    testImplementation("org.postgresql:postgresql:42.7.7")
    testImplementation("org.testcontainers:testcontainers:1.20.5")
    testImplementation("org.testcontainers:postgresql:1.20.5")
}
