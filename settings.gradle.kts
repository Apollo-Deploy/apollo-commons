rootProject.name = "apollo-commons"

include(
    ":apollo-commons-core",
    ":apollo-commons-security",
    ":apollo-commons-resilience",
    ":apollo-commons-observability",
    ":apollo-commons-data",
    ":apollo-commons-validation",
    ":apollo-commons-ai",
    ":apollo-commons-streaming",
    ":apollo-commons-testkit",
)

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        val codeArtifactToken: String =
            providers
                .environmentVariable("CODEARTIFACT_AUTH_TOKEN")
                .orElse(providers.gradleProperty("CODEARTIFACT_AUTH_TOKEN"))
                .getOrElse("")

        if (codeArtifactToken.isNotBlank()) {
            maven {
                name = "apolloCodeArtifact"
                url = uri(
                    "https://apollo-deploy-753668406194.d.codeartifact.us-east-1.amazonaws.com" +
                        "/maven/apollo-billing-sdk/",
                )
                credentials {
                    username = "aws"
                    password = codeArtifactToken
                }
            }
        }
        mavenCentral()
    }
}
