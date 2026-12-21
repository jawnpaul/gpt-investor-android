@file:Suppress("UnstableApiUsage")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GPT Investor"
include(":composeApp")
include(":androidApp")
include(":remote:remote")
include(":remote:remotetest")
include(":analytics")
include(":core:design-system")
include(":core:common")
include(":core:preferences")
include(":core:session")
include(":core:navigation")
include(":feature:notification:api")
include(":feature:notification:impl")
include(":feature:authentication:api")
include(":feature:authentication:impl")
include(":feature:guest:impl")
include(":feature:practice:api")
include(":feature:practice:impl")
