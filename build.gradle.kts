plugins {
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.aboutlibraries) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.ktlint) apply false
    // Kotlin, Android and Compose plugins come from build-logic's classpath.
    id("littlebloom.kmp.library") apply false
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
}
