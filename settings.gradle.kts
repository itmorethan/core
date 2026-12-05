plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "itmo-team"

providers.gradleProperty("common.path").orNull?.let { includeBuild(it) }
