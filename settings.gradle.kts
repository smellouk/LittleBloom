rootProject.name = "littlebloom"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

include(
    ":core:model",
    ":core:domain",
    ":core:data",
    ":core:platform",
    ":core:designsystem",
    ":core:testing",
    ":shared",
    ":androidApp",
)
