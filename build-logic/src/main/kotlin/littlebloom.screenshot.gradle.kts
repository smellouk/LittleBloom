// Screenshot tests (Roborazzi + Robolectric) on the KMP android host tests (`androidHostTest`).
//
// Apply after `littlebloom.kmp.compose`. It
// - applies the Roborazzi Gradle plugin (put on the classpath by the root build script),
// - adds the test dependencies to `androidHostTest`,
// - compiles the shared screenshot helpers (`captureThemed`, `LbScreenshotTest`) from
//   core/designsystem/src/screenshotTestFixtures into this module's host tests,
// - stores goldens in `src/androidHostTest/screenshots/`.
//
// See docs/TESTING.md §4.

import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.withGroovyBuilder
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

pluginManager.apply("io.github.takahirom.roborazzi")

val libs = the<VersionCatalogsExtension>().named("libs")
fun lib(alias: String) = libs.findLibrary(alias).get()

val screenshotDir = layout.projectDirectory.dir("src/androidHostTest/screenshots")

extensions.getByName("roborazzi").withGroovyBuilder {
    (getProperty("outputDir") as DirectoryProperty).set(screenshotDir)
}

extensions.configure<KotlinMultiplatformExtension> {
    sourceSets.named("androidHostTest") {
        kotlin.srcDir(rootProject.file("core/designsystem/src/screenshotTestFixtures/kotlin"))
        dependencies {
            implementation(lib("junit"))
            implementation(lib("androidx-test-junit"))
            implementation(lib("robolectric"))
            implementation(lib("roborazzi"))
            implementation(lib("roborazzi-compose"))
            implementation(lib("roborazzi-junit-rule"))
        }
    }
}

// `check` compares against the committed goldens (Roborazzi switches the host test to verify mode).
tasks.named("check") { dependsOn("verifyRoborazziAndroidHostTest") }

tasks.withType<Test>().configureEach {
    // Other builds run in parallel on the same machine: keep the Robolectric JVM small.
    maxHeapSize = "1536m"
    maxParallelForks = 1
    systemProperty("robolectric.graphicsMode", "NATIVE")
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    systemProperty("littlebloom.screenshotDir", screenshotDir.asFile.absolutePath)
}
