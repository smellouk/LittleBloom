plugins {
    id("littlebloom.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
