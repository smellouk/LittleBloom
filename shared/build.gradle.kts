plugins {
    id("littlebloom.kmp.compose")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(projects.core.model)
            export(projects.core.domain)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.platform)
            implementation(projects.core.designsystem)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.compose.material.icons.extended)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "io.github.smellouk.littlebloom.resources"
}

// Legal texts: docs/legal is the single source of truth (CLAUDE.md rule 7). Copy them into the
// Compose resources before resources are processed. The copies are git-ignored.
val syncLegalTexts by tasks.registering(Sync::class) {
    from(rootProject.layout.projectDirectory.dir("docs/legal")) {
        include("en/*.md", "de/*.md")
    }
    into(layout.projectDirectory.dir("src/commonMain/composeResources/files/legal"))
}
tasks.matching { it.name.contains("ComposeResources", ignoreCase = true) || it.name.startsWith("copyNonXmlValueResources") }
    .configureEach { dependsOn(syncLegalTexts) }
