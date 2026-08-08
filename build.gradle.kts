import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar

/**
 * apollo-commons — root build file.
 *
 * Applies shared configuration to all subprojects via allprojects/subprojects
 * blocks. Each submodule has its own build.gradle.kts for artifact-specific deps.
 */
plugins {
    kotlin("jvm") version "2.3.0" apply false
    kotlin("plugin.serialization") version "2.3.0" apply false
    id("org.jlleitschuh.gradle.ktlint") version "12.3.0" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

group = "com.apollodeploy"
version = providers.gradleProperty("sdkVersion").orElse("0.1.0").get()

subprojects {
    group = rootProject.group
    version = rootProject.version

    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "java-library")
    apply(plugin = "com.vanniktech.maven.publish")

    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
        compilerOptions {
            freeCompilerArgs.addAll("-Xjsr305=strict")
        }
    }

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set("1.5.0")
        android.set(false)
        outputToConsole.set(true)
        coloredOutput.set(true)
    }

    extensions.configure<MavenPublishBaseExtension> {
        configure(
            KotlinJvm(
                javadocJar = JavadocJar.Empty(),
                sourcesJar = SourcesJar.Sources(),
            ),
        )
        publishToMavenCentral()
        signAllPublications()

        pom {
            name.set(project.name)
            description.set("Shared Kotlin library from Apollo Deploy.")
            url.set("https://github.com/Apollo-Deploy/apollo-commons")
            licenses {
                license {
                    name.set("MIT License")
                    url.set("https://opensource.org/license/mit")
                }
            }
            developers {
                developer {
                    id.set("apollo-deploy")
                    name.set("Apollo Deploy")
                    url.set("https://github.com/Apollo-Deploy")
                }
            }
            scm {
                url.set("https://github.com/Apollo-Deploy/apollo-commons")
                connection.set("scm:git:https://github.com/Apollo-Deploy/apollo-commons.git")
                developerConnection.set("scm:git:ssh://git@github.com/Apollo-Deploy/apollo-commons.git")
            }
        }
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }
}
